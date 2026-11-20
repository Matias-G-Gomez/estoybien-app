package com.uade.estoybien.presentation.servicio

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.uade.estoybien.R
import com.uade.estoybien.presentation.MainActivity
import com.uade.estoybien.presentation.alerta.AlertaActivity
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/** Canales y notificaciones: la permanente del monitoreo y la de pantalla completa de la alerta. */
@Singleton
class Notificaciones @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val manager = context.getSystemService(NotificationManager::class.java)

    fun crearCanales() {
        manager.createNotificationChannels(
            listOf(
                NotificationChannel(CANAL_MONITOREO, "Monitoreo activo", NotificationManager.IMPORTANCE_LOW).apply {
                    description = "Aviso permanente mientras EstoyBien detecta caídas"
                    setShowBadge(false)
                },
                NotificationChannel(CANAL_ALERTA, "Alerta de caída", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "Pantalla \"¿Estás bien?\" cuando se detecta una posible caída"
                    // El sonido lo maneja AlarmaRepository en el canal de alarma.
                    setSound(null, null)
                    enableVibration(false)
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                },
            ),
        )
    }

    fun monitoreo(): Notification =
        NotificationCompat.Builder(context, CANAL_MONITOREO)
            .setSmallIcon(R.drawable.ic_notificacion)
            .setContentTitle("EstoyBien está activo")
            .setContentText("Si detectamos una caída te vamos a preguntar si estás bien.")
            .setOngoing(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setContentIntent(abrir(MainActivity::class.java, CODIGO_INICIO))
            .build()

    /**
     * Abre "¿Te caíste?" a pantalla completa, también con el teléfono bloqueado.
     * Si el teléfono está en uso, el sistema la muestra como notificación emergente.
     */
    fun mostrarAlerta() {
        val pantalla = abrir(AlertaActivity::class.java, CODIGO_ALERTA)
        val notificacion = NotificationCompat.Builder(context, CANAL_ALERTA)
            .setSmallIcon(R.drawable.ic_notificacion)
            .setContentTitle("¿Estás bien?")
            .setContentText("Tocá para responder. Si no respondés, avisamos a tus contactos.")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setContentIntent(pantalla)
            .setFullScreenIntent(pantalla, true)
            .build()
        manager.notify(ID_ALERTA, notificacion)
    }

    fun cancelarAlerta() = manager.cancel(ID_ALERTA)

    private fun abrir(destino: Class<*>, codigo: Int): PendingIntent =
        PendingIntent.getActivity(
            context,
            codigo,
            Intent(context, destino).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

    companion object {
        const val CANAL_MONITOREO = "monitoreo"
        const val CANAL_ALERTA = "alerta"
        const val ID_MONITOREO = 1
        const val ID_ALERTA = 2
        private const val CODIGO_INICIO = 10
        private const val CODIGO_ALERTA = 11
    }
}
