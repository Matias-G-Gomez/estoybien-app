package com.uade.estoybien.presentation.alerta

import android.content.Intent
import android.os.Build
import android.os.Bundle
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
                        respuesta = actual.respuesta,
                        progreso = actual.progreso,
                        onCancelar = viewModel::cancelarAvisos,
                    )
                    is EstadoAlerta.Finalizada -> AlertaFinalizadaScreen(
                        estado = actual,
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

    private fun volverAlInicio() {
        startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP))
        finish()
    }
}
