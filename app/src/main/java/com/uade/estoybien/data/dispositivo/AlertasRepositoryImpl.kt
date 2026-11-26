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
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.CallLog
import android.telecom.TelecomManager
import android.telephony.PhoneStateListener
import android.telephony.SmsManager
import android.telephony.TelephonyCallback
import android.telephony.TelephonyManager
import android.util.Log
import androidx.core.content.ContextCompat
import com.uade.estoybien.domain.alerta.CriterioAtendio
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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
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
 * corta a los [CriterioAtendio.TOPE_TIMBRE_SEGUNDOS] (P-02). Al terminar se lee su duración en el
 * registro de llamadas y [CriterioAtendio] decide, con la duración y el tiempo que sonó, si atendió
 * una persona o un contestador.
 */
@Singleton
class AlertasRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
) : AlertasRepository {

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
        val finMs = coroutineScope {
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
            // P-02: al tope se corta, suene o haya atendido el contestador.
            val corte = launch {
                delay(CriterioAtendio.TOPE_TIMBRE_SEGUNDOS * 1_000)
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
        } ?: return ResultadoLlamada.FALLIDA

        val duracion = leerDuracionUltimaLlamada(desde = inicio) ?: return ResultadoLlamada.NO_ATENDIDA
        val total = (finMs - inicio) / 1_000
        return if (CriterioAtendio.atendio(duracion, total)) ResultadoLlamada.ATENDIDA else ResultadoLlamada.NO_ATENDIDA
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
        const val TIMEOUT_SMS_MS = 60_000L
        const val TIMEOUT_INICIO_LLAMADA_MS = 20_000L
        /** Tope para una llamada (timbre + conversación) antes de darla por terminada. */
        const val TIMEOUT_LLAMADA_MS = 30 * 60_000L
        const val INTENTOS_LECTURA_REGISTRO = 5
        const val ESPERA_REGISTRO_MS = 1_000L
        const val MARGEN_REGISTRO_MS = 5_000L
    }
}
