package com.uade.estoybien.domain.model

/** Preferencias del usuario (RNF08). Se guardan en DataStore. */
data class Ajustes(
    val monitoreoActivo: Boolean = false,
    val segundosCuentaRegresiva: Int = SEGUNDOS_POR_DEFECTO,
    val alarmaActiva: Boolean = true,
    val flashActivo: Boolean = true,
    val sensibilidad: Sensibilidad = Sensibilidad.MEDIA,
    val textoSms: String = TEXTO_SMS_POR_DEFECTO,
) {
    companion object {
        const val SEGUNDOS_MIN = 15
        const val SEGUNDOS_MAX = 60
        const val SEGUNDOS_POR_DEFECTO = 30

        /** `{nombre}` se reemplaza por el nombre del perfil al armar el SMS. */
        const val MARCADOR_NOMBRE = "{nombre}"
        const val TEXTO_SMS_POR_DEFECTO = "$MARCADOR_NOMBRE sufrió una posible caída y no responde."
    }
}

enum class Sensibilidad { BAJA, MEDIA, ALTA }
