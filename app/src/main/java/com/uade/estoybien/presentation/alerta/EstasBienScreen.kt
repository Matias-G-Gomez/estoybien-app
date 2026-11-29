package com.uade.estoybien.presentation.alerta

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.uade.estoybien.presentation.theme.EstoyBienTheme
import com.uade.estoybien.presentation.theme.Medidas

/**
 * "¿Estás bien?" (RF03, P-55): una sola pregunta, la cuenta regresiva en números grandes y
 * dos acciones de distinto peso.
 *
 * - Fondo `errorContainer`: transmite urgencia sin la oscuridad de las demás pantallas de la alerta.
 * - "Estoy bien" (120 dp, relleno) es la acción más probable y la más fácil de tocar (ley de Fitts):
 *   la mayoría de las detecciones son falsas alarmas.
 * - "Necesito ayuda" (72 dp, con borde) es secundaria para no tocarla por error.
 * - P-62: los botones quedan **siempre abajo y a la vista**. Con la letra y el zoom del sistema al
 *   máximo no entraba todo y los botones quedaban fuera de la pantalla; ahora lo que se desplaza es
 *   la parte de arriba, y el anillo se achica para dejar lugar.
 */
@Composable
fun EstasBienScreen(
    segundosRestantes: Int,
    segundosTotales: Int,
    esPrueba: Boolean,
    onEstoyBien: () -> Unit,
    onNecesitoAyuda: () -> Unit,
) {
    val colores = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colores.errorContainer)
            .safeDrawingPadding()
            .padding(Medidas.Margen),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Ocupa todo el lugar libre sobre los botones; si no alcanza, se desplaza.
        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = maxHeight),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceEvenly,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (esPrueba) {
                        Text(
                            "Modo prueba: no se avisa a nadie",
                            color = colores.onErrorContainer,
                            style = MaterialTheme.typography.titleMedium,
                            textAlign = TextAlign.Center,
                        )
                    }
                    Text(
                        "¿Estás bien?",
                        color = colores.onErrorContainer,
                        style = MaterialTheme.typography.headlineLarge,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        "Detectamos una posible caída.",
                        color = colores.onErrorContainer,
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center,
                    )
                }

                CuentaRegresiva(segundosRestantes = segundosRestantes, segundosTotales = segundosTotales)

                Text(
                    "Si no respondés, avisamos a tus contactos.",
                    color = colores.onErrorContainer,
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                )
            }
        }

        Column(
            modifier = Modifier.padding(top = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Button(
                onClick = onEstoyBien,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = Medidas.BotonPrincipalAlerta)
                    .semantics { contentDescription = "Estoy bien. Cancela la alerta." },
            ) { Text("Estoy bien", style = MaterialTheme.typography.headlineMedium) }

            OutlinedButton(
                onClick = onNecesitoAyuda,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = Medidas.BotonSecundarioAlerta)
                    .semantics { contentDescription = "Necesito ayuda. Avisa a tus contactos ahora." },
                border = BorderStroke(2.dp, colores.error),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = colores.error),
            ) { Text("Necesito ayuda", style = MaterialTheme.typography.titleLarge) }
        }
    }
}

/** Anillo que se vacía con el número de segundos en el centro. TalkBack lee el tiempo que queda. */
@Composable
private fun CuentaRegresiva(segundosRestantes: Int, segundosTotales: Int) {
    val colores = MaterialTheme.colorScheme
    Box(contentAlignment = Alignment.Center) {
        CircularProgressIndicator(
            progress = { if (segundosTotales > 0) segundosRestantes / segundosTotales.toFloat() else 0f },
            // Hasta 220 dp; con la pantalla agrandada ocupa como mucho la mitad del ancho.
            modifier = Modifier
                .fillMaxWidth(0.5f)
                .widthIn(max = 220.dp)
                .aspectRatio(1f),
            color = colores.error,
            trackColor = colores.error.copy(alpha = 0.2f),
            strokeWidth = 14.dp,
        )
        Text(
            text = segundosRestantes.toString(),
            color = colores.onErrorContainer,
            style = MaterialTheme.typography.displayLarge,
            modifier = Modifier.semantics {
                contentDescription = "Quedan $segundosRestantes segundos"
                liveRegion = LiveRegionMode.Polite
            },
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun EstasBienPreview() {
    EstoyBienTheme {
        EstasBienScreen(segundosRestantes = 14, segundosTotales = 20, esPrueba = false, onEstoyBien = {}, onNecesitoAyuda = {})
    }
}

@Preview(showBackground = true)
@Composable
private fun EstasBienModoPruebaPreview() {
    EstoyBienTheme {
        EstasBienScreen(segundosRestantes = 20, segundosTotales = 20, esPrueba = true, onEstoyBien = {}, onNecesitoAyuda = {})
    }
}
