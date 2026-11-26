package com.uade.estoybien.presentation.servicio

import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.Log
import android.view.View
import android.view.WindowManager

/**
 * Abre "¿Estás bien?" encima de lo que la persona esté usando (WhatsApp, YouTube, etc.).
 *
 * Desde segundo plano Android no deja abrir pantallas: la alerta llega como notificación emergente
 * y hay que tocarla. La excepción son las apps con permiso para **mostrarse sobre otras apps**.
 * Desde Android 15, además, tienen que tener una ventana visible en ese momento: por eso se agrega
 * una ventana de 1 × 1 px, transparente y que no recibe toques, se abre la pantalla y se quita.
 *
 * Sin el permiso, se intenta igual: funciona si EstoyBien está abierta.
 * Algunas marcas (por ejemplo Xiaomi) piden además un permiso propio para abrir ventanas en segundo plano.
 */
object AperturaSobreOtrasApps {

    private const val TAG = "AperturaSobreOtrasApps"
    private const val DURACION_VENTANA_MS = 2_000L

    /** Se llama desde el hilo principal. */
    fun abrir(context: Context, intent: Intent) {
        val ventana = if (Settings.canDrawOverlays(context)) agregarVentanaMinima(context) else null
        try {
            context.startActivity(intent)
        } catch (e: RuntimeException) {
            Log.w(TAG, "No se pudo abrir la alerta; queda la notificación", e)
        }
        ventana?.let { (manager, vista) ->
            Handler(Looper.getMainLooper()).postDelayed({ runCatching { manager.removeView(vista) } }, DURACION_VENTANA_MS)
        }
    }

    private fun agregarVentanaMinima(context: Context): Pair<WindowManager, View>? {
        val manager = context.getSystemService(WindowManager::class.java)
        val vista = View(context)
        val parametros = WindowManager.LayoutParams(
            1,
            1,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
            PixelFormat.TRANSLUCENT,
        )
        return try {
            manager.addView(vista, parametros)
            manager to vista
        } catch (e: RuntimeException) {
            Log.w(TAG, "No se pudo agregar la ventana sobre otras apps", e)
            null
        }
    }
}
