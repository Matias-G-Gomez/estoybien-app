package com.uade.estoybien.domain.usecase

import com.uade.estoybien.domain.model.Ajustes
import com.uade.estoybien.domain.model.Perfil
import com.uade.estoybien.domain.model.Ubicacion
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import javax.inject.Inject

/**
 * Arma el SMS de alerta (RF04): texto configurable, hora, link de mapa y datos médicos.
 * Si no hay ubicación, lo indica en lugar de no enviar nada.
 */
class ConstruirMensajeSms @Inject constructor(clock: Clock) {

    private val zona: ZoneId = clock.zone

    fun construir(textoBase: String, perfil: Perfil?, hora: Instant, ubicacion: Ubicacion?): String {
        val nombre = perfil?.nombre?.takeIf { it.isNotBlank() } ?: "Tu contacto"
        val texto = textoBase.ifBlank { Ajustes.TEXTO_SMS_POR_DEFECTO }
            .replace(Ajustes.MARCADOR_NOMBRE, nombre)

        return buildString {
            append(texto)
            append("\nHora: ").append(FORMATO_HORA.format(hora.atZone(zona)))
            append("\nUbicación: ")
            if (ubicacion != null) {
                append(ubicacion.linkMapa)
                ubicacion.precisionMetros?.let { append(" (±").append(it.toInt()).append(" m)") }
            } else {
                append(UBICACION_NO_DISPONIBLE)
            }
            if (perfil != null && perfil.tieneDatosMedicos) {
                append("\nDatos médicos:")
                perfil.tipoSangre?.let { append(" Sangre ").append(it.etiqueta).append('.') }
                if (perfil.antecedentes.isNotBlank()) append(" Antecedentes: ").append(perfil.antecedentes).append('.')
                if (perfil.alergias.isNotBlank()) append(" Alergias: ").append(perfil.alergias).append('.')
                if (perfil.medicacion.isNotBlank()) append(" Medicación: ").append(perfil.medicacion).append('.')
            }
            append("\n- Enviado por EstoyBien")
        }
    }

    companion object {
        const val UBICACION_NO_DISPONIBLE = "ubicación no disponible"
        private val FORMATO_HORA = DateTimeFormatter.ofPattern("HH:mm 'del' dd/MM/yyyy")
    }
}
