package com.uade.estoybien.domain.model

/** Preferencias del usuario (RNF08). Se guardan en DataStore. */
data class Ajustes(
    val monitoreoActivo: Boolean = false,
    val segundosCuentaRegresiva: Int = SEGUNDOS_POR_DEFECTO,
    /** No se muestra en Ajustes: la alarma siempre suena para que la alerta se note (RNF07). */
    val alarmaActiva: Boolean = true,
    val flashActivo: Boolean = true,
    val sensibilidad: Sensibilidad = Sensibilidad.MEDIA,
    val numeroEmergencia: NumeroEmergencia = NumeroEmergencia.POLICIA_911,
    val textoSms: String = TEXTO_SMS_POR_DEFECTO,
) {
    companion object {
        /** Opciones de "Tiempo para responder" (P-19): 3 opciones fijas son más fáciles que un slider. */
        val OPCIONES_SEGUNDOS = listOf(15, 20, 30)
        const val SEGUNDOS_POR_DEFECTO = 20

        /** `{nombre}` se reemplaza por el nombre del perfil al armar el SMS. */
        const val MARCADOR_NOMBRE = "{nombre}"
        const val TEXTO_SMS_POR_DEFECTO = "$MARCADOR_NOMBRE sufrió una posible caída y no responde."

        /**
         * Devuelve [segundos] si es una de las [OPCIONES_SEGUNDOS]; si no, el valor por defecto.
         * Cubre valores viejos guardados antes de este cambio (por ejemplo, 45 s).
         */
        fun normalizarSegundos(segundos: Int?): Int =
            segundos?.takeIf { it in OPCIONES_SEGUNDOS } ?: SEGUNDOS_POR_DEFECTO
    }
}

enum class Sensibilidad { BAJA, MEDIA, ALTA }

/**
 * Número al que se escala si nadie atiende (PENDIENTES §3).
 * Android no deja que una app llame sola a emergencias: abre el marcador y la persona confirma.
 */
enum class NumeroEmergencia(val numero: String, val etiqueta: String) {
    POLICIA_911("911", "911"),
    SAME_107("107", "107 (SAME)"),
}
