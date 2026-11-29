package com.uade.estoybien.comun

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat

/**
 * Consulta de permisos de Android. Está en `comun/` porque la usan dos capas: `data` (antes de
 * mandar un SMS o llamar) y `presentation` (para mostrar qué falta). No tiene reglas de negocio.
 */
object Permisos {
    /** Los permisos que no existen en la versión de Android del teléfono se consideran concedidos. */
    fun concedido(context: Context, permiso: String): Boolean {
        val minimo = VERSION_MINIMA[permiso]
        if (minimo != null && Build.VERSION.SDK_INT < minimo) return true
        return ContextCompat.checkSelfPermission(context, permiso) == PackageManager.PERMISSION_GRANTED
    }

    fun todosConcedidos(context: Context, permisos: List<String>): Boolean = permisos.all { concedido(context, it) }

    private val VERSION_MINIMA = mapOf(
        Manifest.permission.ACTIVITY_RECOGNITION to Build.VERSION_CODES.Q,
        Manifest.permission.POST_NOTIFICATIONS to Build.VERSION_CODES.TIRAMISU,
    )
}
