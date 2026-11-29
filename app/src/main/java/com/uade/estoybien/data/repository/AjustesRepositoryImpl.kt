package com.uade.estoybien.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.uade.estoybien.domain.model.Ajustes
import com.uade.estoybien.domain.model.NumeroEmergencia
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

    /** Lee y escribe dentro del mismo `edit`, que es atómico: dos cambios seguidos no se pisan. */
    override suspend fun actualizar(cambio: (Ajustes) -> Ajustes) {
        dataStore.edit { prefs ->
            val nuevos = cambio(prefs.aAjustes())
            prefs[MONITOREO_ACTIVO] = nuevos.monitoreoActivo
            prefs[SEGUNDOS] = Ajustes.normalizarSegundos(nuevos.segundosCuentaRegresiva)
            prefs[ALARMA] = nuevos.alarmaActiva
            prefs[FLASH] = nuevos.flashActivo
            prefs[SENSIBILIDAD] = nuevos.sensibilidad.name
            prefs[NUMERO_EMERGENCIA] = nuevos.numeroEmergencia.name
            prefs[ONBOARDING_COMPLETO] = nuevos.onboardingCompleto
            prefs[AVISO_SMS_FALLIDO_VISTO] = nuevos.avisoSmsFallidoVisto
        }
    }

    private fun Preferences.aAjustes(): Ajustes {
        val porDefecto = Ajustes()
        return Ajustes(
            monitoreoActivo = this[MONITOREO_ACTIVO] ?: porDefecto.monitoreoActivo,
            segundosCuentaRegresiva = Ajustes.normalizarSegundos(this[SEGUNDOS]),
            alarmaActiva = this[ALARMA] ?: porDefecto.alarmaActiva,
            flashActivo = this[FLASH] ?: porDefecto.flashActivo,
            sensibilidad = enumPorNombre(this[SENSIBILIDAD], porDefecto.sensibilidad),
            numeroEmergencia = enumPorNombre(this[NUMERO_EMERGENCIA], porDefecto.numeroEmergencia),
            onboardingCompleto = this[ONBOARDING_COMPLETO] ?: porDefecto.onboardingCompleto,
            avisoSmsFallidoVisto = this[AVISO_SMS_FALLIDO_VISTO] ?: porDefecto.avisoSmsFallidoVisto,
        )
    }

    /** Si el valor guardado ya no existe en el enum (porque se renombró), usa [porDefecto] en vez de fallar. */
    private inline fun <reified T : Enum<T>> enumPorNombre(nombre: String?, porDefecto: T): T =
        enumValues<T>().firstOrNull { it.name == nombre } ?: porDefecto

    private companion object {
        val MONITOREO_ACTIVO = booleanPreferencesKey("monitoreoActivo")
        val SEGUNDOS = intPreferencesKey("segundosCuentaRegresiva")
        val ALARMA = booleanPreferencesKey("alarmaActiva")
        val FLASH = booleanPreferencesKey("flashActivo")
        val SENSIBILIDAD = stringPreferencesKey("sensibilidad")
        val NUMERO_EMERGENCIA = stringPreferencesKey("numeroEmergencia")
        // "textoSms" ya no se lee ni se escribe (P-37); si quedó guardado de una versión vieja, no molesta.
        val ONBOARDING_COMPLETO = booleanPreferencesKey("onboardingCompleto")
        val AVISO_SMS_FALLIDO_VISTO = longPreferencesKey("avisoSmsFallidoVisto")
    }
}
