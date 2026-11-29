package com.uade.estoybien.presentation.componentes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.uade.estoybien.presentation.theme.Medidas

/**
 * P-60: confirmación como hoja inferior, igual en toda la app.
 *
 * Se usa en lugar de un diálogo porque los botones quedan abajo, cerca del pulgar, y pueden
 * ser grandes (80 dp). Tocar afuera o deslizar hacia abajo equivale a [onCancelar].
 *
 * @param urgente pinta el botón de confirmar en rojo. Solo para acciones que avisan a otras
 *   personas o que dejan a la persona sin protección.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HojaConfirmacion(
    titulo: String,
    mensaje: AnnotatedString,
    textoConfirmar: String,
    textoCancelar: String,
    onConfirmar: () -> Unit,
    onCancelar: () -> Unit,
    urgente: Boolean = false,
) {
    val colores = MaterialTheme.colorScheme
    ModalBottomSheet(onDismissRequest = onCancelar) {
        Column(
            modifier = Modifier
                .padding(horizontal = Medidas.Margen)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(titulo, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
            Text(mensaje, style = MaterialTheme.typography.bodyLarge)
            Button(
                onClick = onConfirmar,
                modifier = Modifier.fillMaxWidth().heightIn(min = Medidas.BotonConfirmacion),
                colors = if (urgente) {
                    ButtonDefaults.buttonColors(containerColor = colores.error, contentColor = colores.onError)
                } else {
                    ButtonDefaults.buttonColors()
                },
            ) { Text(textoConfirmar, style = MaterialTheme.typography.titleMedium) }
            OutlinedButton(
                onClick = onCancelar,
                modifier = Modifier.fillMaxWidth().heightIn(min = Medidas.BotonConfirmacion),
            ) { Text(textoCancelar, style = MaterialTheme.typography.titleMedium) }
        }
    }
}

/** Para los mensajes sin negritas. */
@Composable
fun HojaConfirmacion(
    titulo: String,
    mensaje: String,
    textoConfirmar: String,
    textoCancelar: String,
    onConfirmar: () -> Unit,
    onCancelar: () -> Unit,
    urgente: Boolean = false,
) = HojaConfirmacion(titulo, AnnotatedString(mensaje), textoConfirmar, textoCancelar, onConfirmar, onCancelar, urgente)
