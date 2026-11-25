package com.uade.estoybien.data.local

import com.uade.estoybien.domain.model.ContactoEmergencia
import com.uade.estoybien.domain.model.EventoCaida
import com.uade.estoybien.domain.model.IntentoAviso
import com.uade.estoybien.domain.model.Perfil
import com.uade.estoybien.domain.model.Ubicacion

// Conversión entidad de Room <-> modelo de dominio.

fun PerfilEntity.aDominio() = Perfil(
    nombre = nombre,
    fechaNacimiento = fechaNacimiento,
    tipoSangre = tipoSangre,
    antecedentes = antecedentes,
    alergias = alergias,
    medicacion = medicacion,
)

fun Perfil.aEntidad() = PerfilEntity(
    nombre = nombre,
    fechaNacimiento = fechaNacimiento,
    tipoSangre = tipoSangre,
    antecedentes = antecedentes,
    alergias = alergias,
    medicacion = medicacion,
)

fun ContactoEntity.aDominio() = ContactoEmergencia(
    id = id,
    nombre = nombre,
    telefono = telefono,
    relacion = relacion,
    prioridad = prioridad,
)

fun ContactoEmergencia.aEntidad() = ContactoEntity(
    id = id,
    nombre = nombre,
    telefono = telefono,
    relacion = relacion,
    prioridad = prioridad,
)

fun EventoConIntentos.aDominio() = EventoCaida(
    id = evento.id,
    fechaHora = evento.fechaHora,
    ubicacion = if (evento.latitud != null && evento.longitud != null) {
        Ubicacion(evento.latitud, evento.longitud, evento.precisionMetros)
    } else {
        null
    },
    actividadDetectada = evento.actividadDetectada,
    magnitudImpactoG = evento.magnitudImpacto,
    resultado = evento.resultado,
    intentos = intentos.sortedBy { it.fechaHora }.map { it.aDominio() },
    origen = evento.origen,
    esPrueba = evento.esPrueba,
)

fun EventoCaida.aEntidad() = EventoCaidaEntity(
    id = id,
    fechaHora = fechaHora,
    latitud = ubicacion?.latitud,
    longitud = ubicacion?.longitud,
    precisionMetros = ubicacion?.precisionMetros,
    actividadDetectada = actividadDetectada,
    magnitudImpacto = magnitudImpactoG,
    resultado = resultado,
    origen = origen,
    esPrueba = esPrueba,
)

fun IntentoAvisoEntity.aDominio() = IntentoAviso(
    id = id,
    eventoId = eventoId,
    contactoId = contactoId,
    nombreContacto = nombreContacto,
    telefonoContacto = telefonoContacto,
    tipo = tipo,
    estado = estado,
    fechaHora = fechaHora,
    reintentos = reintentos,
)

fun IntentoAviso.aEntidad() = IntentoAvisoEntity(
    id = id,
    eventoId = eventoId,
    contactoId = contactoId,
    nombreContacto = nombreContacto,
    telefonoContacto = telefonoContacto,
    tipo = tipo,
    estado = estado,
    fechaHora = fechaHora,
    reintentos = reintentos,
)
