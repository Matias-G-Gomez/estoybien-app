package com.uade.estoybien.presentation.perfil

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.uade.estoybien.domain.model.TipoSangre
import com.uade.estoybien.presentation.componentes.Cargando
import com.uade.estoybien.presentation.theme.Medidas

/** RF01: datos personales y médicos opcionales. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PerfilScreen(
    onboarding: Boolean,
    onGuardado: () -> Unit,
    onVolver: () -> Unit,
    viewModel: PerfilViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()

    LaunchedEffect(estado.guardado) {
        if (estado.guardado) {
            viewModel.guardadoInformado()
            onGuardado()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (onboarding) "Tus datos" else "Perfil") },
                navigationIcon = {
                    IconButton(onClick = onVolver, modifier = Modifier.size(Medidas.BotonGrande)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
            )
        },
    ) { relleno ->
        if (estado.cargando) {
            Cargando("Cargando tu perfil…", Modifier.padding(relleno))
            return@Scaffold
        }
        Column(
            modifier = Modifier
                .padding(relleno)
                .verticalScroll(rememberScrollState())
                .padding(Medidas.Margen),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            OutlinedTextField(
                value = estado.nombre,
                onValueChange = { valor -> viewModel.cambiar { it.copy(nombre = valor) } },
                label = { Text("Nombre") },
                isError = estado.errorNombre != null,
                supportingText = { Text(estado.errorNombre ?: "Así te van a nombrar en el SMS") },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = estado.fechaNacimiento,
                onValueChange = { valor -> viewModel.cambiar { it.copy(fechaNacimiento = valor) } },
                label = { Text("Fecha de nacimiento (opcional)") },
                placeholder = { Text("dd/mm/aaaa") },
                isError = estado.errorFecha != null,
                supportingText = estado.errorFecha?.let { error -> { Text(error) } },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Text("Datos médicos (opcionales)", style = MaterialTheme.typography.titleMedium)
            Text(
                "Se agregan al SMS para que quien te asista los conozca. Quedan solo en este teléfono.",
                style = MaterialTheme.typography.bodyMedium,
            )
            Text("Tipo de sangre", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TipoSangre.entries.forEach { tipo ->
                    FilterChip(
                        selected = estado.tipoSangre == tipo,
                        onClick = {
                            viewModel.cambiar { it.copy(tipoSangre = if (it.tipoSangre == tipo) null else tipo) }
                        },
                        label = { Text(tipo.etiqueta) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }
            CampoLargo("Antecedentes", estado.antecedentes) { valor -> viewModel.cambiar { it.copy(antecedentes = valor) } }
            CampoLargo("Alergias", estado.alergias) { valor -> viewModel.cambiar { it.copy(alergias = valor) } }
            CampoLargo("Medicación", estado.medicacion) { valor -> viewModel.cambiar { it.copy(medicacion = valor) } }

            Button(
                onClick = viewModel::guardar,
                enabled = !estado.guardando,
                modifier = Modifier.fillMaxWidth().heightIn(min = Medidas.BotonGrande),
            ) { Text(if (onboarding) "Guardar y seguir" else "Guardar") }
        }
    }
}

@Composable
private fun CampoLargo(etiqueta: String, valor: String, onCambio: (String) -> Unit) {
    OutlinedTextField(
        value = valor,
        onValueChange = onCambio,
        label = { Text(etiqueta) },
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        minLines = 2,
        modifier = Modifier.fillMaxWidth(),
    )
}
