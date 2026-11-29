package com.uade.estoybien.domain.usecase

import com.uade.estoybien.domain.model.NumeroEmergencia
import com.uade.estoybien.domain.model.Perfil
import com.uade.estoybien.domain.model.Ubicacion
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import javax.inject.Inject

/**
 * Arma los SMS que reciben los contactos (RF04, P-17). Todos terminan con la firma de la app.
 *
 * - [construir]: la alerta, con hora, link de mapa y datos médicos.
 * - [designacion]: al agregar a alguien como contacto de emergencia.
 * - [nadieAtendio]: antes de abrir el marcador de emergencias (P-12).
 * - [falsaAlarma]: si la persona cancela después de haber avisado (P-15).
 * - [conDemora] y [seguimientoUbicacion]: para los SMS que salen tarde o sin ubicación (P-32, P-36).
 *
 * Si no hay ubicación, lo indica en lugar de no enviar nada.
 */
class ConstruirMensajeSms @Inject constructor(clock: Clock) {

    private val zona: ZoneId = clock.zone

    /**
     * El texto es fijo (P-37): un mensaje editable podía quedar vacío o confuso justo en una
     * emergencia. Se ve tal cual en la vista previa de Configuración.
     */
    fun construir(perfil: Perfil?, hora: Instant, ubicacion: Ubicacion?): String {
        val texto = "${nombreDe(perfil)} sufrió una posible caída y no responde."

        return buildString {
            append(texto)
            append("\nHora: ").append(FORMATO_HORA.format(hora.atZone(zona)))
            append("\nUbicación: ").append(textoUbicacion(ubicacion))
            append("\n").append(llamalo(perfil))
            if (perfil != null && perfil.tieneDatosMedicos) {
                append("\nDatos médicos:")
                perfil.tipoSangre?.let { append(" Sangre ").append(it.etiqueta).append('.') }
                if (perfil.antecedentes.isNotBlank()) append(" Antecedentes: ").append(perfil.antecedentes).append('.')
                if (perfil.alergias.isNotBlank()) append(" Alergias: ").append(perfil.alergias).append('.')
                if (perfil.medicacion.isNotBlank()) append(" Medicación: ").append(perfil.medicacion).append('.')
            }
            append(FIRMA)
        }
    }

    /** Avisa al familiar que fue elegido y, de paso, detecta números inválidos antes de una emergencia. */
    fun designacion(perfil: Perfil?): String =
        "Hola. ${nombreDe(perfil)} te eligió como contacto de emergencia. " +
            "Si detectamos una posible caída te vamos a avisar por SMS y por llamada. " +
            "En ese momento podés llamar a ${nombreDe(perfil)}: la app atiende sola. " +
            "No hace falta que respondas.$FIRMA"

    /** 2.º SMS: nadie devolvió la llamada (o no se pudo llamar); se ofrece el número de emergencias. */
    fun nadieAtendio(perfil: Perfil?, numero: NumeroEmergencia, ubicacion: Ubicacion?): String =
        "${nombreDe(perfil)} sigue sin responder y nadie nos devolvió la llamada. " +
            "Si podés, llamá al ${numero.etiqueta}. ${llamalo(perfil)}" +
            "\nUbicación: ${textoUbicacion(ubicacion)}$FIRMA"

    fun falsaAlarma(perfil: Perfil?, horaAlerta: Instant): String =
        "${nombreDe(perfil)} está bien: canceló la alerta de las ${hora(horaAlerta)}. " +
            "Fue una falsa alarma, no hace falta que hagas nada.$FIRMA"

    /** Sufijo para un SMS que salió cuando volvió la señal (PENDIENTES §4.2). */
    fun conDemora(mensaje: String, horaAlerta: Instant): String =
        "$mensaje\n(enviado con demora, alerta de las ${hora(horaAlerta)})"

    /** Cuando el primer SMS salió sin ubicación y el GPS la encontró después. */
    fun seguimientoUbicacion(perfil: Perfil?, ubicacion: Ubicacion): String =
        "Ubicación de ${nombreDe(perfil)}: ${textoUbicacion(ubicacion)}$FIRMA"

    /**
     * Durante la alerta, la app atiende sola las llamadas de los contactos: es la forma de escuchar
     * y hablarle a la persona, y de confirmar que alguien se enteró.
     */
    private fun llamalo(perfil: Perfil?): String =
        "Si no te atiende, llamá a ${nombreDe(perfil)}: la app atiende sola."

    private fun nombreDe(perfil: Perfil?): String = perfil?.nombre?.takeIf { it.isNotBlank() } ?: NOMBRE_GENERICO

    private fun hora(instante: Instant): String = FORMATO_HORA_CORTA.format(instante.atZone(zona))

    private fun textoUbicacion(ubicacion: Ubicacion?): String = when (ubicacion) {
        null -> UBICACION_NO_DISPONIBLE
        else -> buildString {
            append(ubicacion.linkMapa)
            ubicacion.precisionMetros?.let { append(" (±").append(it.toInt()).append(" m)") }
        }
    }

    companion object {
        const val UBICACION_NO_DISPONIBLE = "ubicación no disponible"
        const val NOMBRE_GENERICO = "Tu contacto"
        const val FIRMA = "\n- Enviado por EstoyBien"
        private val FORMATO_HORA = DateTimeFormatter.ofPattern("HH:mm 'del' dd/MM/yyyy")
        private val FORMATO_HORA_CORTA = DateTimeFormatter.ofPattern("HH:mm")
    }
}
