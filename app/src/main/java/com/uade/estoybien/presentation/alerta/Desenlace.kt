package com.uade.estoybien.presentation.alerta

import com.uade.estoybien.domain.alerta.CriterioAtendio
import com.uade.estoybien.domain.model.EstadoAlerta
import com.uade.estoybien.domain.model.EstadoAviso
import com.uade.estoybien.domain.model.RespuestaAlerta
import com.uade.estoybien.domain.model.ResultadoEvento

/**
 * Qué le mostramos a la persona cuando termina una alerta (P-57).
 *
 * @property ofrecerEmergencias true si la persona puede seguir sin ayuda: la pantalla se muestra
 *   en rojo y con el botón para llamar al número de emergencias.
 */
data class Desenlace(
    val titulo: String,
    val detalle: String,
    val ofrecerEmergencias: Boolean,
)

/**
 * Traduce el final de la alerta a lo que ve la persona.
 *
 * Es una función pura (no usa Android) para poder testear cada caso. Regla principal:
 * **nunca afirmar que se avisó si no salió ningún SMS**, aunque el resultado sea "nadie atendió".
 */
fun desenlaceDe(estado: EstadoAlerta.Finalizada): Desenlace {
    if (estado.caida.esPrueba) {
        return Desenlace("Prueba terminada", detalleDePrueba(estado.respuesta), ofrecerEmergencias = false)
    }

    val progreso = estado.progreso
    val smsEnviados = progreso?.smsEnviados ?: 0
    val noPudimosAvisar = Desenlace(
        titulo = "No pudimos avisar",
        detalle = "No salió ningún SMS y nadie atendió. Si podés, llamá a emergencias.",
        ofrecerEmergencias = true,
    )

    return when (estado.resultado) {
        ResultadoEvento.LLAMADA_ATENDIDA -> {
            // La única confirmación segura: el contacto llamó. Se dice eso, sin prometer más.
            val confirmo = progreso?.contactoQueConfirmo
            val quien = confirmo?.nombre ?: "Tu contacto"
            val recibieron = if (smsEnviados == 1) "recibió" else "recibieron"
            val conSms = progreso?.sms.orEmpty().filter { it.estado == EstadoAviso.ENVIADO }.map { it.contacto.id }
            val extra = when {
                smsEnviados == 0 -> ""
                // El único que recibió el SMS es el mismo que llamó: "Además, 1 contacto…" sonaba a otra persona.
                confirmo != null && conSms == listOf(confirmo.id) -> " También recibió el SMS con tu ubicación."
                else -> " Además, ${contactos(smsEnviados)} $recibieron el SMS con tu ubicación."
            }
            Desenlace("$quien se enteró", "Te llamó, así que sabe que te caíste. Si vuelve a llamar, la app atiende sola.$extra", ofrecerEmergencias = false)
        }
        ResultadoEvento.ATENDIO_SIN_CONFIRMAR -> {
            // P-13: atendió alguien o el contestador. No se dice "Nadie confirmó" (alguien atendió),
            // pero tampoco "se enteró": por las dudas se sigue ofreciendo el 911.
            val atendieron = progreso?.atendieron.orEmpty().map { it.nombre }
            val quien = nombres(atendieron).ifEmpty { "Tu contacto" }
            val verbo = if (atendieron.size > 1) "atendieron" else "atendió"
            val recibieron = if (smsEnviados == 1) "recibió" else "recibieron"
            val sms = if (smsEnviados > 0) " ${contactos(smsEnviados).replaceFirstChar { it.uppercase() }} $recibieron el SMS con tu ubicación." else ""
            Desenlace(
                titulo = "$quien $verbo",
                detalle = "La llamada se corta sola a los ${CriterioAtendio.CORTE_LLAMADA_SEGUNDOS} segundos.$sms Si no llegaron a hablar, " +
                    "que te llame: la app atiende sola. Si necesitás ayuda ya, llamá a emergencias.",
                ofrecerEmergencias = true,
            )
        }
        ResultadoEvento.NADIE_ATENDIO ->
            if (smsEnviados > 0) {
                Desenlace(
                    titulo = "Nadie confirmó",
                    detalle = "Enviamos el SMS con tu ubicación a ${contactos(smsEnviados)}, pero nadie nos devolvió la llamada. " +
                        "Si podés, llamá a emergencias.",
                    ofrecerEmergencias = true,
                )
            } else {
                noPudimosAvisar
            }
        ResultadoEvento.EMERGENCIAS -> {
            // P-12: la app no llama sola; la persona toca el botón "Llamar al 911" de esta pantalla.
            val numero = progreso?.numeroEmergencia?.etiqueta ?: "911"
            val tocaLlamar = "Tocá \"Llamar al $numero\": se abre el teléfono. Si el número no aparece, marcá $numero."
            when {
                smsEnviados > 0 -> Desenlace(
                    titulo = "Nadie confirmó",
                    detalle = "Enviamos el SMS con tu ubicación a ${contactos(smsEnviados)}, pero nadie nos devolvió la llamada. $tocaLlamar",
                    ofrecerEmergencias = true,
                )
                progreso?.sms.isNullOrEmpty() -> Desenlace(
                    titulo = "Llamá al $numero",
                    detalle = "No tenés contactos de emergencia cargados. $tocaLlamar",
                    ofrecerEmergencias = true,
                )
                else -> Desenlace(
                    titulo = "No pudimos avisar",
                    detalle = "No salió ningún SMS y nadie nos devolvió la llamada. $tocaLlamar",
                    ofrecerEmergencias = true,
                )
            }
        }
        ResultadoEvento.AVISO_FALLIDO -> noPudimosAvisar
        // Sin señal para llamar, pero al menos un SMS salió (también aparece en eventos anteriores a P-11).
        ResultadoEvento.SMS_ENVIADO ->
            Desenlace(
                titulo = "Alerta enviada",
                detalle = "Enviamos el SMS con tu ubicación a ${contactos(smsEnviados)}, pero no hubo señal para llamar. " +
                    "Si podés, llamá a emergencias.",
                ofrecerEmergencias = true,
            )
        ResultadoEvento.FALSA_ALARMA ->
            Desenlace("Qué bueno que estés bien", "No avisamos a nadie. Quedó registrado en el historial.", ofrecerEmergencias = false)
        ResultadoEvento.CANCELADA -> {
            // P-15: a quienes ya se enteraron les sale un SMS de falsa alarma.
            val avisados = progreso?.contactosAvisados?.size ?: 0
            val detalle = if (avisados > 0) {
                "Dejamos de pedir ayuda. Les estamos enviando un SMS a ${contactos(avisados)} para avisarles que estás bien."
            } else {
                "Dejamos de pedir ayuda. No habíamos avisado a nadie todavía."
            }
            Desenlace("Alerta cancelada", detalle, ofrecerEmergencias = false)
        }
        ResultadoEvento.PENDIENTE, null -> Desenlace("Alerta registrada", "", ofrecerEmergencias = false)
    }
}

private fun detalleDePrueba(respuesta: RespuestaAlerta): String = when (respuesta) {
    RespuestaAlerta.ESTOY_BIEN -> "En una caída real, \"Estoy bien\" cancela todo y no se avisa a nadie."
    RespuestaAlerta.ME_CAI, RespuestaAlerta.SIN_RESPUESTA ->
        "En una caída real enviaríamos un SMS con tu ubicación a todos tus contactos, los llamaríamos en orden " +
            "y, si nadie atiende, te mostraríamos el botón para llamar al número de emergencias."
}

/** "Juan", "Juan y Ana", "Juan, Ana y Luis". */
private fun nombres(lista: List<String>): String = when (lista.size) {
    0 -> ""
    1 -> lista[0]
    else -> lista.dropLast(1).joinToString(", ") + " y " + lista.last()
}

private fun contactos(cantidad: Int): String = if (cantidad == 1) "1 contacto" else "$cantidad contactos"
