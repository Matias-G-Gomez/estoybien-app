package com.uade.estoybien.presentation.permisos

/** Antes del primer permiso. */
const val INDICE_BIENVENIDA = -1

/**
 * P-52: el próximo permiso a pedir después de [actual], salteando los que ya están concedidos
 * (por ejemplo, si reinstaló la app o interrumpió el onboarding). null = no queda ninguno.
 */
fun siguientePasoPendiente(actual: Int, total: Int, yaConcedido: (Int) -> Boolean): Int? =
    ((actual + 1) until total).firstOrNull { !yaConcedido(it) }
