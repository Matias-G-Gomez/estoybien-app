package com.uade.estoybien.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.uade.estoybien.domain.model.Ajustes
import com.uade.estoybien.domain.model.Sensibilidad
import com.uade.estoybien.domain.repository.AjustesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/** Ajustes en DataStore (Preferences): pares clave-valor simples, reactivos con Flow. */
@Singleton
class AjustesRepositoryImpl @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) : AjustesRepository {

    override val ajustes: Flow<Ajustes> = dataStore.data
        .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
        .map { it.aAjustes() }

    override suspend fun actualizar(cambio: (Ajustes) -> Ajustes) {
        dataStore.edit { prefs ->
            val nuevos = cambio(prefs.aAjustes())
            prefs[MONITOREO_ACTIVO] = nuevos.monitoreoActivo
            prefs[SEGUNDOS] = nuevos.segundosCuentaRegresiva.coerceIn(Ajustes.SEGUNDOS_MIN, Ajustes.SEGUNDOS_MAX)
            prefs[ALARMA] = nuevos.alarmaActiva
            prefs[FLASH] = nuevos.flashActivo
            prefs[SENSIBILIDAD] = nuevos.sensibilidad.name
            prefs[TEXTO_SMS] = nuevos.textoSms
        }
    }

    private fun Preferences.aAjustes(): Ajustes {
        val porDefecto = Ajustes()
        return Ajustes(
            monitoreoActivo = this[MONITOREO_ACTIVO] ?: porDefecto.monitoreoActivo,
            segundosCuentaRegresiva = this[SEGUNDOS] ?: porDefecto.segundosCuentaRegresiva,
            alarmaActiva = this[ALARMA] ?: porDefecto.alarmaActiva,
            flashActivo = this[FLASH] ?: porDefecto.flashActivo,
            sensibilidad = this[SENSIBILIDAD]
                ?.let { nombre -> Sensibilidad.entries.firstOrNull { it.name == nombre } }
                ?: porDefecto.sensibilidad,
            textoSms = this[TEXTO_SMS] ?: porDefecto.textoSms,
        )
    }

    private companion object {
        val MONITOREO_ACTIVO = booleanPreferencesKey("monitoreoActivo")
        val SEGUNDOS = intPreferencesKey("segundosCuentaRegresiva")
        val ALARMA = booleanPreferencesKey("alarmaActiva")
        val FLASH = booleanPreferencesKey("flashActivo")
        val SENSIBILIDAD = stringPreferencesKey("sensibilidad")
        val TEXTO_SMS = stringPreferencesKey("textoSms")
    }
}
