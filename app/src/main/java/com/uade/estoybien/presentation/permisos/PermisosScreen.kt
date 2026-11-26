package com.uade.estoybien.presentation.permisos

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.uade.estoybien.data.dispositivo.Permisos
import com.uade.estoybien.presentation.theme.Medidas

/** Un grupo de permisos con la explicación que se muestra antes de pedirlo (RNF10). */
data class GrupoPermiso(
    val titulo: String,
    val paraQue: String,
    val siSeRechaza: String,
    val permisos: List<String>,
    /** P-61: sin este permiso la persona no se entera de la alerta. */
    val esencial: Boolean = false,
)

private val gruposPermisos = buildList {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        add(
            GrupoPermiso(
                "Notificaciones",
                "Para mostrar que el monitoreo está activo y abrir la pantalla \"¿Estás bien?\".",
                "Con el teléfono bloqueado no vas a ver la alerta ni vas a poder cancelarla. Igual avisamos a tus contactos.",
                listOf(Manifest.permission.POST_NOTIFICATIONS),
                esencial = true,
            ),
        )
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        add(
            GrupoPermiso(
                "Actividad física",
                "Para saber si vas en un vehículo y no confundir una frenada con una caída.",
                "Puede haber más falsas alarmas al viajar en auto o colectivo.",
                listOf(Manifest.permission.ACTIVITY_RECOGNITION),
            ),
        )
    }
    add(
        GrupoPermiso(
            "Contactos",
            "Para que elijas de tu agenda a quién avisar. Solo guardamos a quienes elijas.",
            "Vas a tener que cargar los contactos a mano.",
            listOf(Manifest.permission.READ_CONTACTS),
        ),
    )
    add(
        GrupoPermiso(
            "Ubicación",
            "Para mandar a tus contactos un link con el lugar donde te caíste. Solo se usa en una alerta.",
            "El SMS va a decir \"ubicación no disponible\".",
            listOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION),
        ),
    )
    add(
        GrupoPermiso(
            "Enviar SMS",
            "Para avisar a tus contactos aunque no tengas internet.",
            "No vamos a poder avisar a nadie por SMS.",
            listOf(Manifest.permission.SEND_SMS),
        ),
    )
    add(
        GrupoPermiso(
            "Llamadas",
            "Para llamar a tus contactos uno por uno, saber si atendieron y cortar si atiende el contestador.",
            "No vamos a poder llamar a tus contactos; solo se enviará el SMS.",
            listOf(
                Manifest.permission.CALL_PHONE,
                Manifest.permission.READ_PHONE_STATE,
                Manifest.permission.READ_CALL_LOG,
                Manifest.permission.ANSWER_PHONE_CALLS,
            ),
        ),
    )
}

/**
 * Revisar los permisos después del primer uso (el primer uso es [OnboardingScreen]). Cada permiso
 * explica para qué sirve y qué deja de funcionar si se rechaza; si se rechazó, ofrece ir a los
 * ajustes del sistema para activarlo.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PermisosScreen(onContinuar: () -> Unit) {
    val context = LocalContext.current
    // Se incrementa al volver a la pantalla para releer el estado de los permisos.
    var refresco by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) {
        refresco++
        onPauseOrDispose { }
    }
    var rechazados by rememberSaveable { mutableStateOf(setOf<String>()) }
    val lanzador = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { resultado ->
        rechazados = rechazados + resultado.filterValues { !it }.keys
        refresco++
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Permisos") }) },
    ) { relleno ->
        LazyColumn(
            modifier = Modifier.padding(relleno),
            contentPadding = PaddingValues(Medidas.Margen),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            items(gruposPermisos, key = { it.titulo }) { grupo ->
                val concedido = refresco >= 0 && Permisos.todosConcedidos(context, grupo.permisos)
                TarjetaPermiso(
                    titulo = grupo.titulo,
                    paraQue = grupo.paraQue,
                    siSeRechaza = grupo.siSeRechaza,
                    esencial = grupo.esencial,
                    concedido = concedido,
                    rechazado = grupo.permisos.any { it in rechazados },
                    onPermitir = { lanzador.launch(grupo.permisos.toTypedArray()) },
                    onAbrirAjustes = { context.startActivity(ajustesDeLaApp(context)) },
                )
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                item {
                    val manager = context.getSystemService(NotificationManager::class.java)
                    TarjetaPermiso(
                        titulo = "Alerta en pantalla completa",
                        paraQue = "Para que \"¿Estás bien?\" aparezca aunque el teléfono esté bloqueado.",
                        siSeRechaza = "La alerta llega como notificación y hay que tocarla.",
                        esencial = true,
                        concedido = refresco >= 0 && manager.canUseFullScreenIntent(),
                        rechazado = true,
                        onPermitir = {},
                        onAbrirAjustes = {
                            context.startActivity(
                                Intent(
                                    Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                                    Uri.fromParts("package", context.packageName, null),
                                ),
                            )
                        },
                    )
                }
            }
            item {
                TarjetaPermiso(
                    titulo = "Mostrar sobre otras apps",
                    paraQue = "Para que \"¿Estás bien?\" aparezca aunque estés usando otra app.",
                    siSeRechaza = "Si estás usando otra app, la alerta llega como notificación y hay que tocarla.",
                    esencial = true,
                    concedido = refresco >= 0 && Settings.canDrawOverlays(context),
                    rechazado = true,
                    onPermitir = {},
                    onAbrirAjustes = {
                        context.startActivity(
                            Intent(
                                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                Uri.fromParts("package", context.packageName, null),
                            ),
                        )
                    },
                )
            }
            item {
                Button(
                    onClick = onContinuar,
                    modifier = Modifier.fillMaxWidth().heightIn(min = Medidas.BotonGrande),
                ) { Text("Listo") }
            }
        }
    }
}

@Composable
private fun TarjetaPermiso(
    titulo: String,
    paraQue: String,
    siSeRechaza: String,
    esencial: Boolean = false,
    concedido: Boolean,
    rechazado: Boolean,
    onPermitir: () -> Unit,
    onAbrirAjustes: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (concedido) Icons.Filled.CheckCircle else Icons.Filled.Warning,
                    contentDescription = if (concedido) "Concedido" else "Pendiente",
                    // Colores del tema: el verde fijo de antes no se distinguía en modo oscuro.
                    tint = if (concedido) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                )
                Text(titulo, modifier = Modifier.padding(start = 8.dp), style = MaterialTheme.typography.titleMedium)
            }
            if (esencial) {
                Text("Esencial", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelLarge)
            }
            Text(paraQue, style = MaterialTheme.typography.bodyMedium)
            if (!concedido) {
                if (rechazado) {
                    Text("Si no lo activás: $siSeRechaza", style = MaterialTheme.typography.bodyMedium)
                    OutlinedButton(
                        onClick = onAbrirAjustes,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
                            .semantics { contentDescription = "Abrir ajustes del sistema para $titulo" },
                    ) { Text("Activar en Ajustes") }
                } else {
                    Button(
                        onClick = onPermitir,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
                            .semantics { contentDescription = "Permitir $titulo" },
                    ) { Text("Permitir") }
                }
            }
        }
    }
}

internal fun ajustesDeLaApp(context: Context) =
    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
