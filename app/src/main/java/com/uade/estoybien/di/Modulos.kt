package com.uade.estoybien.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room.Room
import com.uade.estoybien.data.dispositivo.ActividadRepositoryImpl
import com.uade.estoybien.data.dispositivo.AgendaRepositoryImpl
import com.uade.estoybien.data.dispositivo.AlarmaRepositoryImpl
import com.uade.estoybien.data.dispositivo.AlertasRepositoryImpl
import com.uade.estoybien.data.dispositivo.ConectividadRepositoryImpl
import com.uade.estoybien.data.dispositivo.EstadoSenalRepositoryImpl
import com.uade.estoybien.data.dispositivo.SensoresRepositoryImpl
import com.uade.estoybien.data.dispositivo.UbicacionRepositoryImpl
import com.uade.estoybien.data.local.ContactoDao
import com.uade.estoybien.data.local.EstoyBienDatabase
import com.uade.estoybien.data.local.EventoDao
import com.uade.estoybien.data.local.PerfilDao
import com.uade.estoybien.data.repository.AjustesRepositoryImpl
import com.uade.estoybien.data.repository.ContactosRepositoryImpl
import com.uade.estoybien.data.repository.EventosRepositoryImpl
import com.uade.estoybien.data.repository.PerfilRepositoryImpl
import com.uade.estoybien.domain.alerta.CoordinadorAlerta
import com.uade.estoybien.domain.repository.ActividadRepository
import com.uade.estoybien.domain.repository.AgendaRepository
import com.uade.estoybien.domain.repository.AjustesRepository
import com.uade.estoybien.domain.repository.AlarmaRepository
import com.uade.estoybien.domain.repository.AlertasRepository
import com.uade.estoybien.domain.repository.ConectividadRepository
import com.uade.estoybien.domain.repository.ContactosRepository
import com.uade.estoybien.domain.repository.EstadoSenalRepository
import com.uade.estoybien.domain.repository.EventosRepository
import com.uade.estoybien.domain.repository.PerfilRepository
import com.uade.estoybien.domain.repository.SensoresRepository
import com.uade.estoybien.domain.repository.UbicacionRepository
import com.uade.estoybien.domain.usecase.ResolverAlertaUseCase
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import java.time.Clock
import javax.inject.Qualifier
import javax.inject.Singleton

/** Alcance de corrutinas que vive mientras viva el proceso (no se cancela al cerrar pantallas). */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class AlcanceAplicacion

@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Provides
    @Singleton
    fun reloj(): Clock = Clock.systemDefaultZone()

    @Provides
    @Singleton
    @AlcanceAplicacion
    fun alcanceAplicacion(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Provides
    @Singleton
    fun coordinadorAlerta(
        ajustesRepository: AjustesRepository,
        alarmaRepository: AlarmaRepository,
        resolverAlerta: ResolverAlertaUseCase,
        alertasRepository: AlertasRepository,
        eventosRepository: EventosRepository,
        @AlcanceAplicacion scope: CoroutineScope,
    ): CoordinadorAlerta = CoordinadorAlerta(
        ajustesRepository,
        alarmaRepository,
        resolverAlerta,
        alertasRepository,
        eventosRepository,
        scope,
    )
}

@Module
@InstallIn(SingletonComponent::class)
object PersistenciaModule {
    @Provides
    @Singleton
    fun baseDeDatos(@ApplicationContext context: Context): EstoyBienDatabase =
        Room.databaseBuilder(context, EstoyBienDatabase::class.java, EstoyBienDatabase.NOMBRE).build()

    @Provides
    fun perfilDao(db: EstoyBienDatabase): PerfilDao = db.perfilDao()

    @Provides
    fun contactoDao(db: EstoyBienDatabase): ContactoDao = db.contactoDao()

    @Provides
    fun eventoDao(db: EstoyBienDatabase): EventoDao = db.eventoDao()

    @Provides
    @Singleton
    fun dataStore(@ApplicationContext context: Context): DataStore<Preferences> =
        PreferenceDataStoreFactory.create { context.preferencesDataStoreFile("ajustes") }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoriosModule {
    @Binds abstract fun perfil(impl: PerfilRepositoryImpl): PerfilRepository
    @Binds abstract fun contactos(impl: ContactosRepositoryImpl): ContactosRepository
    @Binds abstract fun ajustes(impl: AjustesRepositoryImpl): AjustesRepository
    @Binds abstract fun eventos(impl: EventosRepositoryImpl): EventosRepository
    @Binds abstract fun sensores(impl: SensoresRepositoryImpl): SensoresRepository
    @Binds abstract fun actividad(impl: ActividadRepositoryImpl): ActividadRepository
    @Binds abstract fun ubicacion(impl: UbicacionRepositoryImpl): UbicacionRepository
    @Binds abstract fun alertas(impl: AlertasRepositoryImpl): AlertasRepository
    @Binds abstract fun alarma(impl: AlarmaRepositoryImpl): AlarmaRepository
    @Binds abstract fun agenda(impl: AgendaRepositoryImpl): AgendaRepository
    @Binds abstract fun estadoSenal(impl: EstadoSenalRepositoryImpl): EstadoSenalRepository
    @Binds abstract fun conectividad(impl: ConectividadRepositoryImpl): ConectividadRepository
}
