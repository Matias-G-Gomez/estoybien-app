package com.uade.estoybien.data.dispositivo

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.CallLog
import android.telecom.TelecomManager
import android.telephony.PhoneStateListener
import android.telephony.SmsManager
import android.telephony.TelephonyCallback
import android.telephony.TelephonyManager
import android.util.Log
import android.view.KeyEvent
import androidx.core.content.ContextCompat
import com.uade.estoybien.comun.Permisos
import com.uade.estoybien.domain.alerta.CriterioAtendio
import com.uade.estoybien.domain.alerta.MismoTelefono
import com.uade.estoybien.domain.model.ResultadoLlamada
import com.uade.estoybien.domain.repository.AlertasRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Telefonía: SMS con SmsManager y llamadas con TelecomManager. Ninguna necesita internet.
 *
 * Android no informa si el otro atendió. Cada llamada sale con el altavoz encendido (P-33) y se
 * corta a los [CriterioAtendio.CORTE_LLAMADA_SEGUNDOS] (P-02). Al terminar se lee su duración en el
 * registro de llamadas y [CriterioAtendio] decide, con la duración y el tiempo que sonó, si atendió
 * una persona o un contestador.
 */
@Singleton
class AlertasRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
) : AlertasRepository {

    /** true mientras la app le está haciendo una llamada a un contacto (la cascada). */
    private val llamadaDeLaCascada = AtomicBoolean(false)

    override suspend fun enviarSms(telefono: String, mensaje: String): Boolean {
        if (!Permisos.concedido(context, Manifest.permission.SEND_SMS)) return false

        val smsManager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(SmsManager::class.java)
        } else {
            @Suppress("DEPRECATION")
            SmsManager.getDefault()
        }
        val partes = smsManager.divideMessage(mensaje)
        val accion = "$ACCION_SMS_ENVIADO.${UUID.randomUUID()}"
        val resultados = Channel<Int>(Channel.UNLIMITED)
        val receptor = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                resultados.trySend(resultCode)
            }
        }
        ContextCompat.registerReceiver(context, receptor, IntentFilter(accion), ContextCompat.RECEIVER_NOT_EXPORTED)
        return try {
            val confirmaciones = ArrayList(
                partes.indices.map { parte ->
                    PendingIntent.getBroadcast(
                        context,
                        parte,
                        Intent(accion).setPackage(context.packageName),
                        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_ONE_SHOT,
                    )
                },
            )
            smsManager.sendMultipartTextMessage(telefono, null, partes, confirmaciones, null)
            withTimeoutOrNull(TIMEOUT_SMS_MS) {
                repeat(partes.size) {
                    if (resultados.receive() != Activity.RESULT_OK) return@withTimeoutOrNull false
                }
                true
            } ?: false
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Falló el envío de SMS", e)
            false
        } finally {
            context.unregisterReceiver(receptor)
        }
    }

    @SuppressLint("MissingPermission")
    override suspend fun llamar(telefono: String): ResultadoLlamada {
        val necesarios = listOf(
            Manifest.permission.CALL_PHONE,
            Manifest.permission.READ_PHONE_STATE,
            Manifest.permission.READ_CALL_LOG,
        )
        if (!Permisos.todosConcedidos(context, necesarios)) return ResultadoLlamada.FALLIDA

        val inicio = System.currentTimeMillis()
        llamadaDeLaCascada.set(true)
        val finMs: Long? = try {
            coroutineScope {
                val descolgada = AtomicBoolean(false)
                // Se escucha antes de llamar para no perder el paso a "descolgado".
                val fin = async {
                    estadosDeLlamada().first { estado ->
                        if (estado == TelephonyManager.CALL_STATE_OFFHOOK) descolgada.set(true)
                        descolgada.get() && estado == TelephonyManager.CALL_STATE_IDLE
                    }
                    System.currentTimeMillis()
                }
                try {
                    // TelecomManager.placeCall funciona aunque la app esté en segundo plano,
                    // a diferencia de abrir un Intent ACTION_CALL. P-33: arranca con el altavoz,
                    // porque el celular puede haber quedado lejos de la persona.
                    val extras = Bundle().apply {
                        putBoolean(TelecomManager.EXTRA_START_CALL_WITH_SPEAKERPHONE, true)
                    }
                    context.getSystemService(TelecomManager::class.java)
                        .placeCall(Uri.fromParts("tel", telefono, null), extras)
                } catch (e: SecurityException) {
                    fin.cancel()
                    return@coroutineScope null
                }
                // Si la llamada ni siquiera arranca, no tiene sentido esperar.
                val vigilante = launch {
                    delay(TIMEOUT_INICIO_LLAMADA_MS)
                    if (!descolgada.get()) fin.cancel()
                }
                // P-02: al tope se corta, suene, haya atendido una persona o el contestador.
                val corte = launch {
                    delay(CriterioAtendio.CORTE_LLAMADA_SEGUNDOS * 1_000)
                    cortarLlamada()
                }
                val terminada = withTimeoutOrNull(TIMEOUT_LLAMADA_MS) {
                    try {
                        fin.await()
                    } catch (e: CancellationException) {
                        ensureActive()
                        null
                    }
                }
                vigilante.cancel()
                corte.cancel()
                fin.cancel()
                terminada
            }
        } catch (e: CancellationException) {
            // "Ya estoy bien" durante la llamada: se corta, no queda abierta con el altavoz.
            cortarLlamada()
            throw e
        } finally {
            llamadaDeLaCascada.set(false)
        }
        if (finMs == null) return ResultadoLlamada.FALLIDA

        val duracion = leerDuracionUltimaLlamada(desde = inicio) ?: return ResultadoLlamada.NO_ATENDIDA
        val total = (finMs - inicio) / 1_000
        val atendio = CriterioAtendio.atendio(duracion, total)
        // Para calibrar CriterioAtendio con llamadas reales (filtrar Logcat por "AlertasRepository").
        Log.i(TAG, "Llamada: total=${total}s, conectada=${duracion}s, sonó=${total - duracion}s, atendió=$atendio")
        return if (atendio) ResultadoLlamada.ATENDIDA else ResultadoLlamada.NO_ATENDIDA
    }

    /** La persona tocó "Llamar al 911": se corta la llamada de la cascada, si hay una. */
    override fun cortarLlamadaDeLaCascada() {
        if (llamadaDeLaCascada.get()) cortarLlamada()
    }

    /** Sin permiso para leer el estado del teléfono se asume que no: la cascada sigue como antes. */
    override fun hayLlamadaEnCurso(): Boolean = try {
        @Suppress("DEPRECATION")
        context.getSystemService(TelephonyManager::class.java).callState != TelephonyManager.CALL_STATE_IDLE
    } catch (e: SecurityException) {
        false
    }

    /**
     * P-02: corta la llamada en curso. Necesita `ANSWER_PHONE_CALLS` y Android 9 o más. Si no se
     * puede, la llamada sigue hasta que corte el otro lado y [CriterioAtendio] igual la evalúa
     * por el tiempo que sonó.
     */
    @SuppressLint("MissingPermission")
    private fun cortarLlamada() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return
        if (!Permisos.concedido(context, Manifest.permission.ANSWER_PHONE_CALLS)) return
        try {
            // Deprecado en Android 10 para apps de relojes, pero sigue funcionando con el permiso.
            @Suppress("DEPRECATION")
            val cortada = context.getSystemService(TelecomManager::class.java).endCall()
            if (!cortada) Log.w(TAG, "El sistema no dejó cortar la llamada")
        } catch (e: SecurityException) {
            Log.w(TAG, "Sin permiso para cortar la llamada", e)
        }
    }

    /**
     * No abre nada por su cuenta. En la prueba con un celular real (Samsung A70, bloqueado), abrir el
     * marcador del celular tapaba la pantalla de EstoyBien y pedía desbloquear. Ahora el paso de
     * emergencia lo muestra la propia alerta, que se ve sobre el bloqueo, con el botón grande
     * "Llamar al 911" (ver `AlertaActivity`). Devuelve false si el celular no puede hacer llamadas.
     */
    override suspend fun abrirMarcadorEmergencia(numero: String): Boolean =
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_TELEPHONY)

    /**
     * Escucha las llamadas entrantes. Si llama uno de [telefonos], emite su número (se enteró) y la
     * app **atiende sola**.
     *
     * - Si el celular está en otra llamada (por ejemplo, la cascada sonando en un contestador), no
     *   la atiende enseguida: espera a que esa termine (la app la corta a los 40 s). Así las dos
     *   llamadas no se cruzan. En la prueba con un Samsung A70, cortar la propia y atender la nueva
     *   a la vez no anduvo: Android, al cortar, rechaza la llamada que está sonando.
     * - Pide el altavoz, pero en una llamada que entra el audio lo maneja la app de teléfono de la
     *   marca y puede ignorarlo (el Samsung A70 lo ignoró). Ver docs/LIMITACIONES.md.
     *
     * El número entrante llega en `EXTRA_INCOMING_NUMBER` solo con `READ_CALL_LOG`. Atender necesita
     * `ANSWER_PHONE_CALLS`. Los dos ya se piden para la cascada.
     */
    override fun atenderLlamadasDe(telefonos: List<String>): Flow<String> = callbackFlow {
        val necesarios = listOf(
            Manifest.permission.READ_PHONE_STATE,
            Manifest.permission.READ_CALL_LOG,
            Manifest.permission.ANSWER_PHONE_CALLS,
        )
        val faltan = necesarios.filterNot { Permisos.concedido(context, it) }
        if (telefonos.isEmpty() || faltan.isNotEmpty()) {
            // Sin permisos no se puede: el flujo queda abierto sin emitir y la escalada sigue igual.
            Log.w(TAG, "Atender: no se escucha (contactos=${telefonos.size}, faltan permisos=$faltan)")
            awaitClose { }
            return@callbackFlow
        }
        Log.i(TAG, "Atender: escuchando llamadas de ${telefonos.size} contactos")
        // El sistema avisa "sonando" más de una vez por llamada: se atiende una sola vez.
        var atendiendo = false
        val receptor = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                val estado = intent.getStringExtra(TelephonyManager.EXTRA_STATE)
                @Suppress("DEPRECATION")
                val entrante = intent.getStringExtra(TelephonyManager.EXTRA_INCOMING_NUMBER)
                // Solo los últimos 4 dígitos en el registro, por privacidad.
                Log.i(TAG, "Atender: estado=$estado, número=${entrante?.takeLast(4) ?: "sin número"}")
                if (estado == TelephonyManager.EXTRA_STATE_IDLE) atendiendo = false
                if (estado != TelephonyManager.EXTRA_STATE_RINGING || entrante == null || atendiendo) return
                val contacto = telefonos.firstOrNull { MismoTelefono.coinciden(it, entrante) }
                if (contacto == null) {
                    Log.i(TAG, "Atender: no es un contacto de emergencia; suena normal")
                    return
                }
                atendiendo = true
                // Que el contacto llame ya prueba que se enteró: es la confirmación.
                Log.i(TAG, "Atender: llama un contacto de emergencia")
                trySend(contacto)
                atenderCuandoSeLibere(intentos = SEGUNDOS_ESPERA_LIBRE)
            }
        }
        ContextCompat.registerReceiver(
            context,
            receptor,
            IntentFilter(TelephonyManager.ACTION_PHONE_STATE_CHANGED),
            // EXPORTED: lo manda el proceso de telefonía, no el sistema; con NOT_EXPORTED, en Android 12
            // o menos ContextCompat exige un permiso propio que ese proceso no tiene y no llega nunca.
            // Es seguro: ACTION_PHONE_STATE_CHANGED es una difusión protegida que solo manda Android.
            ContextCompat.RECEIVER_EXPORTED,
        )
        awaitClose { context.unregisterReceiver(receptor) }
    }

    /**
     * Revisa una vez por segundo: si el contacto sigue llamando y el celular ya no está en otra
     * llamada, atiende. Si el contacto cortó, no hace nada.
     */
    private fun atenderCuandoSeLibere(intentos: Int) {
        Handler(Looper.getMainLooper()).postDelayed({
            val telefonia = context.getSystemService(TelephonyManager::class.java)
            val audio = context.getSystemService(AudioManager::class.java)
            @Suppress("DEPRECATION")
            val sonando = telefonia.callState == TelephonyManager.CALL_STATE_RINGING
            // MODE_IN_CALL mientras suena = hay otra llamada en curso (llamada en espera).
            val enOtraLlamada = audio.mode == AudioManager.MODE_IN_CALL
            when {
                !sonando -> Log.i(TAG, "Atender: el contacto ya no está llamando")
                enOtraLlamada && intentos > 0 -> atenderCuandoSeLibere(intentos - 1)
                enOtraLlamada -> Log.i(TAG, "Atender: la otra llamada no terminó; suena normal")
                else -> atender()
            }
        }, 1_000L)
    }

    /**
     * Atiende con `acceptRingingCall`. Algunos celulares lo ignoran sin dar error (pasó una vez en
     * el Samsung A70): si sigue sonando, se simula el botón de los auriculares, que también atiende.
     */
    @SuppressLint("MissingPermission")
    private fun atender() {
        val principal = Handler(Looper.getMainLooper())
        try {
            // Deprecado en Android 10 para apps de relojes, pero sigue funcionando con el permiso.
            @Suppress("DEPRECATION")
            context.getSystemService(TelecomManager::class.java).acceptRingingCall()
            Log.i(TAG, "Atender: atendiendo")
        } catch (e: Exception) {
            Log.w(TAG, "Atender: acceptRingingCall falló", e)
        }
        principal.postDelayed({
            val telefonia = context.getSystemService(TelephonyManager::class.java)
            val audio = context.getSystemService(AudioManager::class.java)
            @Suppress("DEPRECATION")
            if (telefonia.callState == TelephonyManager.CALL_STATE_RINGING) {
                Log.i(TAG, "Atender: sigue sonando; se atiende con el botón de auriculares")
                audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_HEADSETHOOK))
                audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_HEADSETHOOK))
            }
        }, 1_500L)
        // Se pide el altavoz; hay marcas que lo ignoran en llamadas entrantes.
        principal.postDelayed({ pedirAltavoz() }, 2_500L)
    }

    private fun pedirAltavoz() {
        val audio = context.getSystemService(AudioManager::class.java)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                audio.availableCommunicationDevices
                    .firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER }
                    ?.let { audio.setCommunicationDevice(it) }
            } else {
                @Suppress("DEPRECATION")
                audio.isSpeakerphoneOn = true
            }
            @Suppress("DEPRECATION")
            Log.i(TAG, "Atender: altavoz=${if (audio.isSpeakerphoneOn) "sí" else "no (la marca no lo permite)"}")
        } catch (e: Exception) {
            Log.w(TAG, "Atender: no se pudo pedir el altavoz", e)
        }
    }

    @SuppressLint("MissingPermission")
    private fun estadosDeLlamada(): Flow<Int> = callbackFlow {
        val telephony = context.getSystemService(TelephonyManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val callback = object : TelephonyCallback(), TelephonyCallback.CallStateListener {
                override fun onCallStateChanged(estado: Int) {
                    trySend(estado)
                }
            }
            telephony.registerTelephonyCallback(context.mainExecutor, callback)
            awaitClose { telephony.unregisterTelephonyCallback(callback) }
        } else {
            @Suppress("DEPRECATION")
            val listener = object : PhoneStateListener() {
                @Deprecated("Deprecated in Java")
                override fun onCallStateChanged(estado: Int, numero: String?) {
                    trySend(estado)
                }
            }
            @Suppress("DEPRECATION")
            telephony.listen(listener, PhoneStateListener.LISTEN_CALL_STATE)
            @Suppress("DEPRECATION")
            awaitClose { telephony.listen(listener, PhoneStateListener.LISTEN_NONE) }
        }
    }.flowOn(Dispatchers.Main)

    /** El sistema escribe el registro unos instantes después de cortar: se reintenta unas veces. */
    private suspend fun leerDuracionUltimaLlamada(desde: Long): Long? = withContext(Dispatchers.IO) {
        repeat(INTENTOS_LECTURA_REGISTRO) {
            delay(ESPERA_REGISTRO_MS)
            val duracion = try {
                context.contentResolver.query(
                    CallLog.Calls.CONTENT_URI,
                    arrayOf(CallLog.Calls.DURATION),
                    "${CallLog.Calls.TYPE} = ? AND ${CallLog.Calls.DATE} >= ?",
                    arrayOf(CallLog.Calls.OUTGOING_TYPE.toString(), (desde - MARGEN_REGISTRO_MS).toString()),
                    "${CallLog.Calls.DATE} DESC",
                )?.use { cursor -> if (cursor.moveToFirst()) cursor.getLong(0) else null }
            } catch (e: SecurityException) {
                null
            }
            if (duracion != null) return@withContext duracion
        }
        null
    }

    private companion object {
        const val TAG = "AlertasRepository"
        const val ACCION_SMS_ENVIADO = "com.uade.estoybien.SMS_ENVIADO"
        /**
         * Cuánto se espera a que termine otra llamada antes de atender la del contacto: lo que
         * dura una llamada de la cascada, más un margen.
         */
        val SEGUNDOS_ESPERA_LIBRE = (CriterioAtendio.CORTE_LLAMADA_SEGUNDOS + 5).toInt()
        const val TIMEOUT_SMS_MS = 60_000L
        const val TIMEOUT_INICIO_LLAMADA_MS = 20_000L
        /** Tope para una llamada (timbre + conversación) antes de darla por terminada. */
        const val TIMEOUT_LLAMADA_MS = 30 * 60_000L
        const val INTENTOS_LECTURA_REGISTRO = 5
        const val ESPERA_REGISTRO_MS = 1_000L
        const val MARGEN_REGISTRO_MS = 5_000L
    }
}
