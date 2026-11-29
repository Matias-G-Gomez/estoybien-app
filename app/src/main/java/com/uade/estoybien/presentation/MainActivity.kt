package com.uade.estoybien.presentation

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.uade.estoybien.presentation.componentes.Cargando
import com.uade.estoybien.presentation.navegacion.EstoyBienNavHost
import com.uade.estoybien.presentation.theme.EstoyBienTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            EstoyBienTheme {
                val inicio by viewModel.destinoInicial.collectAsStateWithLifecycle()
                when (val destino = inicio) {
                    null -> Cargando("Cargando…")
                    else -> EstoyBienNavHost(destinoInicial = destino)
                }
            }
        }
    }
}
