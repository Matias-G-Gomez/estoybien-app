package com.uade.estoybien.presentation

import com.uade.estoybien.presentation.navegacion.Rutas

/**
 * Por qué pantalla arranca la app (P-37).
 *
 * - Si ya se completó el onboarding alguna vez, siempre Inicio: aunque después se borren
 *   los contactos, Inicio deja pedir ayuda y explica qué falta.
 * - Si no, Inicio solo cuando ya hay perfil y contactos. Cubre a quien configuró la app
 *   antes de que existiera la marca de "onboarding completo".
 * - En cualquier otro caso, la bienvenida.
 *
 * Es una función pura para poder testear cada caso sin Android.
 */
fun destinoInicial(onboardingCompleto: Boolean, tienePerfil: Boolean, tieneContactos: Boolean): String =
    if (onboardingCompleto || (tienePerfil && tieneContactos)) Rutas.INICIO else Rutas.BIENVENIDA
