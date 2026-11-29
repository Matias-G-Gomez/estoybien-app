package com.uade.estoybien.presentation.theme

import androidx.compose.ui.unit.dp

/**
 * Tamaños del diseño (P-50). Cuanto más importante y urgente es una acción, más grande el botón
 * (ley de Fitts): la persona puede estar nerviosa, con poca vista o tocando con una sola mano.
 */
object Medidas {
    /** "Estoy bien" en "¿Estás bien?": la acción más probable y la más grande de la app. */
    val BotonPrincipalAlerta = 120.dp

    /** RNF05: botones de la alerta de al menos 96 dp de alto. */
    val BotonAlerta = 96.dp

    /** "Necesito ayuda": secundario en la alerta, para no tocarlo por error. */
    val BotonSecundarioAlerta = 72.dp

    /** P-60: botones de las hojas de confirmación, más grandes que los comunes porque deciden algo importante. */
    val BotonConfirmacion = 80.dp

    /** Botones comunes ("Listo", "Guardar") y flecha de volver. */
    val BotonGrande = 56.dp

    val Margen = 20.dp
}
