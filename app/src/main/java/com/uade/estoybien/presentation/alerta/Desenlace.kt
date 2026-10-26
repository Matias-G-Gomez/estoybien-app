package com.uade.estoybien.presentation.alerta

import com.uade.estoybien.domain.model.EstadoAlerta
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
            val quien = progreso?.contactoQueAtendio?.nombre ?: "Tu contacto"
            val extra = if (smsEnviados > 0) " Además, ${contactos(smsEnviados)} recibieron el SMS con tu ubicación." else ""
            Desenlace("Ayuda en camino", "$quien atendió la llamada.$extra", ofrecerEmergencias = false)
        }
        ResultadoEvento.NADIE_ATENDIO ->
            if (smsEnviados > 0) {
                Desenlace(
                    titulo = "Nadie atendió",
                    detalle = "Enviamos el SMS con tu ubicación a ${contactos(smsEnviados)}, pero nadie atendió la llamada. " +
                        "Si podés, llamá a emergencias.",
                    ofrecerEmergencias = true,
                )
            } else {
                noPudimosAvisar
            }
        ResultadoEvento.AVISO_FALLIDO -> noPudimosAvisar
        // Resultado del flujo anterior a P-11 (solo SMS); puede aparecer en eventos viejos.
        ResultadoEvento.SMS_ENVIADO ->
            Desenlace("Alerta enviada", "Enviamos el SMS con tu ubicación a ${contactos(smsEnviados)}.", ofrecerEmergencias = false)
        ResultadoEvento.FALSA_ALARMA ->
            Desenlace("Qué bueno que estés bien", "No avisamos a nadie. Quedó registrado en el historial.", ofrecerEmergencias = false)
        ResultadoEvento.CANCELADA ->
            Desenlace(
                titulo = "Alerta cancelada",
                detalle = "Dejamos de llamar. Los SMS que ya salieron no se pueden deshacer: avisales a tus contactos que estás bien.",
                ofrecerEmergencias = false,
            )
        ResultadoEvento.PENDIENTE, null -> Desenlace("Alerta registrada", "", ofrecerEmergencias = false)
    }
}

private fun detalleDePrueba(respuesta: RespuestaAlerta): String = when (respuesta) {
    RespuestaAlerta.ESTOY_BIEN -> "En una caída real, \"Estoy bien\" cancela todo y no se avisa a nadie."
    RespuestaAlerta.ME_CAI, RespuestaAlerta.SIN_RESPUESTA ->
        "En una caída real enviaríamos un SMS con tu ubicación a todos tus contactos y los llamaríamos en orden."
}

private fun contactos(cantidad: Int): String = if (cantidad == 1) "1 contacto" else "$cantidad contactos"
