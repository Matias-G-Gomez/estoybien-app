package com.uade.estoybien.presentation.alerta

import android.content.Context
import android.content.Intent
import com.uade.estoybien.di.AlcanceAplicacion
import com.uade.estoybien.domain.alerta.CoordinadorAlerta
import com.uade.estoybien.domain.model.EstadoAlerta
import com.uade.estoybien.domain.model.PasoEscalamiento
import com.uade.estoybien.presentation.servicio.AperturaSobreOtrasApps
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Mientras la app llama a un contacto, la pantalla de llamada del teléfono tapa la alerta, y al
 * volver a la app aparecía Inicio, sin "Ya estoy bien" ni "Llamar al 911" (prueba en el celular,
 * 28/11). Esta clase vuelve a poner la alerta adelante:
 * - unos segundos después de que empieza cada llamada de la cascada (la llamada sigue, con altavoz),
 * - y al empezar la pausa entre vueltas.
 *
 * Usa el mismo mecanismo que la alerta para abrirse encima de otras apps ([AperturaSobreOtrasApps]).
 * Nunca durante una llamada que hizo la persona: la cascada no llama si ya hay una en curso.
 */
@Singleton
class AlertaAlFrente @Inject constructor(
    @ApplicationContext private val context: Context,
    private val coordinador: CoordinadorAlerta,
    @AlcanceAplicacion private val scope: CoroutineScope,
) {
    fun iniciar() {
        scope.launch {
            coordinador.estado
                .map { estado -> (estado as? EstadoAlerta.Avisando)?.progreso?.paso }
                .distinctUntilChanged()
                .collectLatest { paso ->
                    when (paso) {
                        is PasoEscalamiento.Llamando -> {
                            // Se deja que aparezca la pantalla de llamada y se vuelve a la alerta.
                            delay(ESPERA_PANTALLA_LLAMADA_MS)
                            traerAlFrente()
                        }
                        is PasoEscalamiento.EsperandoVuelta -> traerAlFrente()
                        else -> Unit
                    }
                }
        }
    }

    private suspend fun traerAlFrente() = withContext(Dispatchers.Main) {
        val intent = Intent(context, AlertaActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
        AperturaSobreOtrasApps.abrir(context, intent)
    }

    private companion object {
        const val ESPERA_PANTALLA_LLAMADA_MS = 3_000L
    }
}
