package com.uade.estoybien.domain.alerta

/**
 * P-13: cuándo se considera que un contacto "atendió" una llamada.
 *
 * Android no avisa si el otro atendió; solo se conoce la duración de la llamada, que se lee
 * del registro de llamadas. Antes alcanzaba con que durara más de 0 s, y eso cuenta como
 * atendidos los rechazos y los cortes inmediatos. Ahora hace falta [UMBRAL_ATENDIO_SEGUNDOS].
 *
 * Limitación conocida: un contestador automático que tarda más de ese umbral sigue contando
 * como "atendió". Se documenta en la entrega (P-77).
 *
 * Es Kotlin puro, sin dependencias de Android, para poder probarlo sin dispositivo.
 */
object CriterioAtendio {
    const val UMBRAL_ATENDIO_SEGUNDOS = 10L

    fun atendio(duracionSegundos: Long): Boolean = duracionSegundos >= UMBRAL_ATENDIO_SEGUNDOS
}
