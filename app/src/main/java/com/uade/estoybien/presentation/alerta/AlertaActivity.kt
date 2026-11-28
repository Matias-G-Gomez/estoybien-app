package com.uade.estoybien.presentation.alerta

import android.app.KeyguardManager
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.telecom.TelecomManager
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.uade.estoybien.domain.model.EstadoAlerta
import com.uade.estoybien.presentation.MainActivity
import com.uade.estoybien.presentation.theme.EstoyBienTheme
import dagger.hilt.android.AndroidEntryPoint

/**
 * Pantalla completa de la alerta. Aparece sobre la pantalla de bloqueo y enciende la pantalla.
 * Muestra según el estado del coordinador: "¿Estás bien?", avisando o resumen final.
 */
@AndroidEntryPoint
class AlertaActivity : ComponentActivity() {

    private val viewModel: AlertaViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        mostrarSobreBloqueo()

        setContent {
            EstoyBienTheme {
                val estado by viewModel.estado.collectAsStateWithLifecycle()
                val numeroEmergencia by viewModel.numeroEmergencia.collectAsStateWithLifecycle()
                val sinSenal by viewModel.sinSenal.collectAsStateWithLifecycle()
                // Durante la alerta no se sale con "atrás" por accidente: hay que elegir una opción.
                BackHandler(enabled = estado.enCurso) { }

                when (val actual = estado) {
                    EstadoAlerta.Inactiva -> LaunchedEffect(Unit) { volverAlInicio() }
                    is EstadoAlerta.Confirmando -> EstasBienScreen(
                        segundosRestantes = actual.segundosRestantes,
                        segundosTotales = actual.segundosTotales,
                        esPrueba = actual.caida.esPrueba,
                        onEstoyBien = viewModel::estoyBien,
                        onNecesitoAyuda = viewModel::meCai,
                    )
                    is EstadoAlerta.Avisando -> AvisandoScreen(
                        progreso = actual.progreso,
                        sinSenal = sinSenal,
                        onCancelar = viewModel::cancelarAvisos,
                        onLlamarEmergencias = {
                            // Primero se frena la cascada, así el 911 no queda en espera.
                            viewModel.llamarAEmergencias()
                            abrirMarcador(actual.progreso?.numeroEmergencia?.numero ?: numeroEmergencia.numero)
                        },
                    )
                    is EstadoAlerta.Finalizada -> AlertaFinalizadaScreen(
                        estado = actual,
                        numeroEmergencia = numeroEmergencia,
                        onLlamarEmergencias = {
                            viewModel.llamarAEmergencias()
                            abrirMarcador(numeroEmergencia.numero)
                        },
                        // Al cerrar, el estado pasa a Inactiva y se vuelve al inicio.
                        onVolver = viewModel::cerrar,
                    )
                }
            }
        }
    }

    private fun mostrarSobreBloqueo() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON,
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    /**
     * Abre el teléfono para llamar a emergencias; la persona confirma la llamada.
     * Android no permite que una app llame sola a emergencias (ver docs/LIMITACIONES.md).
     *
     * - **Desbloqueado**: el marcador común (ACTION_DIAL, sin permisos), con el número cargado.
     * - **Bloqueado**: el **marcador de emergencia del sistema**, el de "Llamada de emergencia" de la
     *   pantalla de bloqueo, que se abre sin desbloquear. Android no tiene una forma pública de
     *   cargarle el número: algunas marcas lo toman y otras (Samsung) no. Por eso la pantalla dice
     *   que, si no aparece, hay que marcarlo. Si no existe, se usa el común, que pide desbloquear.
     *
     * Todos piden arrancar con altavoz (P-33).
     */
    private fun abrirMarcador(numero: String) {
        val telefono = Uri.parse("tel:$numero")
        val comun = Intent(Intent.ACTION_DIAL, telefono)
        val deEmergencia = Intent(ACCION_MARCADOR_EMERGENCIA, telefono).putExtra(Intent.EXTRA_PHONE_NUMBER, numero)
        val bloqueado = getSystemService(KeyguardManager::class.java).isKeyguardLocked
        val marcadores = if (bloqueado) listOf(deEmergencia, comun) else listOf(comun, deEmergencia)
        marcadores.firstOrNull { intent ->
            try {
                startActivity(intent.putExtra(TelecomManager.EXTRA_START_CALL_WITH_SPEAKERPHONE, true))
                true
            } catch (e: ActivityNotFoundException) {
                false
            }
        }
    }

    private companion object {
        /** Marcador de emergencia del sistema (Android original y la mayoría de las marcas). */
        const val ACCION_MARCADOR_EMERGENCIA = "com.android.phone.EmergencyDialer.DIAL"
    }

    private fun volverAlInicio() {
        startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP))
        finish()
    }
}
