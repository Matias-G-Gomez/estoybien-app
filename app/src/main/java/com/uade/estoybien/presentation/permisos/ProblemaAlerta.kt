package com.uade.estoybien.presentation.permisos

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import com.uade.estoybien.presentation.servicio.Notificaciones

/**
 * P-61: lo que impide que "¿Estás bien?" aparezca sola, con el teléfono bloqueado o con otra app
 * abierta. La escalada igual corre, pero la persona no ve la alerta y no puede cancelarla: por eso
 * se muestra como esencial en Inicio.
 */
enum class ProblemaAlerta(val texto: String, val accion: String) {
    NOTIFICACIONES_APAGADAS(
        "Las notificaciones están apagadas. Si te caés con el celular bloqueado, no vas a ver la alerta ni vas a poder cancelarla.",
        "Activar notificaciones",
    ),
    PANTALLA_COMPLETA_DENEGADA(
        "Con el celular bloqueado, la alerta no se abre sola: llega como notificación y hay que tocarla.",
        "Permitir pantalla completa",
    ),
    SOBRE_OTRAS_APPS_DENEGADO(
        "Si estás usando otra app, la alerta no se abre sola: llega como notificación y hay que tocarla.",
        "Permitir mostrar sobre otras apps",
    ),
}

/**
 * Las notificaciones van primero: sin ellas, el permiso de pantalla completa no alcanza.
 * Después, la pantalla completa (celular bloqueado) y por último mostrarse sobre otras apps.
 */
fun problemaAlerta(
    notificacionesActivas: Boolean,
    canalAlertaActivo: Boolean,
    pantallaCompletaPermitida: Boolean,
    sobreOtrasAppsPermitido: Boolean = true,
): ProblemaAlerta? = when {
    !notificacionesActivas || !canalAlertaActivo -> ProblemaAlerta.NOTIFICACIONES_APAGADAS
    !pantallaCompletaPermitida -> ProblemaAlerta.PANTALLA_COMPLETA_DENEGADA
    !sobreOtrasAppsPermitido -> ProblemaAlerta.SOBRE_OTRAS_APPS_DENEGADO
    else -> null
}

/**
 * Lee el estado real de las notificaciones. El permiso no alcanza: se pueden apagar desde Ajustes
 * en cualquier versión, o apagar solo el canal de la alerta.
 */
fun problemaAlerta(context: Context): ProblemaAlerta? {
    val manager = context.getSystemService(NotificationManager::class.java)
    return problemaAlerta(
        notificacionesActivas = manager.areNotificationsEnabled(),
        canalAlertaActivo = manager.getNotificationChannel(Notificaciones.CANAL_ALERTA)?.importance != NotificationManager.IMPORTANCE_NONE,
        pantallaCompletaPermitida = Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE || manager.canUseFullScreenIntent(),
        sobreOtrasAppsPermitido = Settings.canDrawOverlays(context),
    )
}

/** La pantalla de Ajustes del sistema donde se resuelve el problema, para llegar en un toque. */
fun ajustesParaResolver(context: Context, problema: ProblemaAlerta): Intent = when (problema) {
    ProblemaAlerta.NOTIFICACIONES_APAGADAS ->
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
    ProblemaAlerta.PANTALLA_COMPLETA_DENEGADA ->
        Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, Uri.fromParts("package", context.packageName, null))
    ProblemaAlerta.SOBRE_OTRAS_APPS_DENEGADO ->
        Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.fromParts("package", context.packageName, null))
}
