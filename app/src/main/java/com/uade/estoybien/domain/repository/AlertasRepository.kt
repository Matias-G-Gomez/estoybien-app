package com.uade.estoybien.domain.repository

import com.uade.estoybien.domain.model.ResultadoLlamada
import kotlinx.coroutines.flow.Flow

/** Telefonía: SMS y llamadas por la red celular, sin internet. */
interface AlertasRepository {
    /** Devuelve true si el sistema confirmó el envío de todas las partes del SMS. */
    suspend fun enviarSms(telefono: String, mensaje: String): Boolean
    /** Llama y suspende hasta que la llamada termina. */
    suspend fun llamar(telefono: String): ResultadoLlamada
    /**
     * Paso de emergencia (opción A de PENDIENTES §3): deja lista la llamada al número de
     * emergencias para que la persona la confirme. Android no deja que una app común llame sola
     * a emergencias. Devuelve true si el celular puede llamar.
     */
    suspend fun abrirMarcadorEmergencia(numero: String): Boolean

    /**
     * Mientras se recolecta, si llama uno de [telefonos] (los contactos de emergencia), emite el
     * número tal como está en [telefonos] y la app **atiende sola**: así el contacto puede escuchar y
     * hablarle a la persona aunque esté desmayada o lejos del celular. Si el celular está en otra
     * llamada, espera a que termine para que no se crucen. Las llamadas de otros números suenan normal.
     */
    fun atenderLlamadasDe(telefonos: List<String>): Flow<String>

    /** true si el celular ya está en una llamada (por ejemplo, la persona hablando con el 911). */
    fun hayLlamadaEnCurso(): Boolean = false

    /**
     * Corta la llamada que la app le está haciendo a un contacto, si hay una. Nunca corta otra:
     * ni la de un contacto que llamó ni la que hizo la persona.
     */
    fun cortarLlamadaDeLaCascada() = Unit
}
