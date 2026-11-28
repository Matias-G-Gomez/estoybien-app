package com.uade.estoybien.domain.repository

import com.uade.estoybien.domain.model.Actividad
import com.uade.estoybien.domain.model.Ajustes
import com.uade.estoybien.domain.model.ContactoAgenda
import com.uade.estoybien.domain.model.ContactoEmergencia
import com.uade.estoybien.domain.model.EstadoAviso
import com.uade.estoybien.domain.model.EstadoSenal
import com.uade.estoybien.domain.model.EventoCaida
import com.uade.estoybien.domain.model.IntentoAviso
import com.uade.estoybien.domain.model.LecturaSensor
import com.uade.estoybien.domain.model.Perfil
import com.uade.estoybien.domain.model.ResultadoEvento
import com.uade.estoybien.domain.model.ResultadoLlamada
import com.uade.estoybien.domain.model.Ubicacion
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

// Interfaces que implementa la capa de datos. El dominio solo conoce estos contratos.

interface PerfilRepository {
    val perfil: Flow<Perfil?>
    suspend fun guardar(perfil: Perfil)
}

interface ContactosRepository {
    /** Contactos ordenados por prioridad. */
    val contactos: Flow<List<ContactoEmergencia>>
    suspend fun obtenerContactos(): List<ContactoEmergencia>
    suspend fun obtenerContacto(id: Long): ContactoEmergencia?
    /** Inserta si [ContactoEmergencia.id] es 0; si no, actualiza. Devuelve el id. */
    suspend fun guardar(contacto: ContactoEmergencia): Long
    suspend fun eliminar(id: Long)
    /** Reasigna prioridades 1..N según el orden de [idsEnOrden]. */
    suspend fun reordenar(idsEnOrden: List<Long>)
}

interface AjustesRepository {
    val ajustes: Flow<Ajustes>
    suspend fun actualizar(cambio: (Ajustes) -> Ajustes)
}

interface EventosRepository {
    /** Eventos con sus intentos de aviso, del más nuevo al más viejo. */
    val eventos: Flow<List<EventoCaida>>
    fun observarEvento(id: Long): Flow<EventoCaida?>
    suspend fun crearEvento(evento: EventoCaida): Long
    suspend fun actualizarResultado(eventoId: Long, resultado: ResultadoEvento)
    suspend fun actualizarUbicacion(eventoId: Long, ubicacion: Ubicacion)
    suspend fun registrarIntento(intento: IntentoAviso): Long
    suspend fun actualizarIntento(intentoId: Long, estado: EstadoAviso, reintentos: Int)
}

interface SensoresRepository {
    /** Lecturas de acelerómetro y giroscopio mientras haya un colector activo. */
    fun lecturas(): Flow<LecturaSensor>
    fun acelerometroDisponible(): Boolean
    /** true si el dispositivo tiene sensores "wake-up" y no hace falta mantener la CPU despierta. */
    fun usaSensoresWakeUp(): Boolean
}

interface ActividadRepository {
    /** Último estado informado por Activity Recognition; solo se guarda en memoria. */
    val actividadActual: StateFlow<Actividad>
    suspend fun iniciar()
    fun detener()
}

interface UbicacionRepository {
    /** Ubicación actual o null si no hay permiso o no se pudo obtener. Solo se pide al alertar (RNF04). */
    suspend fun obtenerUbicacionActual(): Ubicacion?
}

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

/** Estado de la red celular para decidir el siguiente paso de la escalada. */
interface EstadoSenalRepository {
    suspend fun estadoActual(): EstadoSenal
    /** P-31: el estado actual y cada cambio mientras haya un colector activo. */
    fun observarEstado(): Flow<EstadoSenal>
}

/** P-54: si hay internet. Solo informativo: los avisos salen por SMS y llamada aunque no haya. */
interface ConectividadRepository {
    fun hayInternet(): Flow<Boolean>
}

/** Alarma sonora, vibración y flash de la pantalla de confirmación (RNF07). */
interface AlarmaRepository {
    fun iniciar(sonido: Boolean, flash: Boolean)
    fun detener()
}

interface AgendaRepository {
    /** Lee nombre y teléfono del contacto elegido en la agenda. [uri] es el resultado del selector. */
    suspend fun leerContacto(uri: String): ContactoAgenda?
    /** P-53: los teléfonos de la agenda, sin repetir. Vacío si no hay permiso o no hay contactos. */
    suspend fun listarContactos(): List<ContactoAgenda>
}
