package com.uade.estoybien.presentation.contactos

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.ContactsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.uade.estoybien.presentation.componentes.Cargando
import com.uade.estoybien.presentation.theme.Medidas

/** Abre el selector de teléfonos del sistema; no requiere permiso de agenda. */
private class ElegirTelefono : ActivityResultContract<Unit, Uri?>() {
    override fun createIntent(context: Context, input: Unit) =
        Intent(Intent.ACTION_PICK).setType(ContactsContract.CommonDataKinds.Phone.CONTENT_TYPE)

    override fun parseResult(resultCode: Int, intent: Intent?): Uri? = intent?.data
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditarContactoScreen(
    onVolver: () -> Unit,
    viewModel: EditarContactoViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val elegirDeAgenda = rememberLauncherForActivityResult(ElegirTelefono()) { uri ->
        uri?.let { viewModel.usarContactoDeAgenda(it.toString()) }
    }

    LaunchedEffect(estado.guardado) {
        if (estado.guardado) onVolver()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (estado.esNuevo) "Nuevo contacto" else "Editar contacto") },
                navigationIcon = {
                    IconButton(onClick = onVolver, modifier = Modifier.size(Medidas.BotonGrande)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
            )
        },
    ) { relleno ->
        if (estado.cargando) {
            Cargando("Cargando…", Modifier.padding(relleno))
            return@Scaffold
        }
        Column(
            modifier = Modifier
                .padding(relleno)
                .verticalScroll(rememberScrollState())
                .padding(Medidas.Margen),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            OutlinedButton(
                onClick = { elegirDeAgenda.launch(Unit) },
                modifier = Modifier.fillMaxWidth().heightIn(min = Medidas.BotonGrande),
            ) { Text("Elegir de la agenda") }

            estado.errorGeneral?.let {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            }

            OutlinedTextField(
                value = estado.nombre,
                onValueChange = { valor -> viewModel.cambiar { it.copy(nombre = valor) } },
                label = { Text("Nombre") },
                isError = estado.errorNombre != null,
                supportingText = estado.errorNombre?.let { error -> { Text(error) } },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = estado.telefono,
                onValueChange = { valor -> viewModel.cambiar { it.copy(telefono = valor) } },
                label = { Text("Teléfono") },
                placeholder = { Text("Ej.: 11 2345 6789") },
                isError = estado.errorTelefono != null,
                supportingText = estado.errorTelefono?.let { error -> { Text(error) } },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = estado.relacion,
                onValueChange = { valor -> viewModel.cambiar { it.copy(relacion = valor) } },
                label = { Text("Relación (opcional)") },
                placeholder = { Text("Ej.: hija, vecino") },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = viewModel::guardar,
                modifier = Modifier.fillMaxWidth().heightIn(min = Medidas.BotonGrande),
            ) { Text("Guardar") }
        }
    }
}
