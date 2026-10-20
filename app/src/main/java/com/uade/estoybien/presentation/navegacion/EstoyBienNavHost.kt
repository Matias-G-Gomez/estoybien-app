package com.uade.estoybien.presentation.navegacion

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.uade.estoybien.presentation.ajustes.AjustesScreen
import com.uade.estoybien.presentation.contactos.ContactosScreen
import com.uade.estoybien.presentation.contactos.EditarContactoScreen
import com.uade.estoybien.presentation.historial.DetalleEventoScreen
import com.uade.estoybien.presentation.historial.HistorialScreen
import com.uade.estoybien.presentation.inicio.InicioScreen
import com.uade.estoybien.presentation.perfil.PerfilScreen
import com.uade.estoybien.presentation.permisos.PermisosScreen

object Rutas {
    const val BIENVENIDA = "bienvenida"
    const val PERFIL = "perfil?onboarding={onboarding}"
    const val CONTACTOS = "contactos?onboarding={onboarding}"
    const val EDITAR_CONTACTO = "contacto/{id}"
    const val INICIO = "inicio"
    const val HISTORIAL = "historial"
    const val DETALLE_EVENTO = "evento/{id}"
    const val AJUSTES = "ajustes"
    const val PERMISOS = "permisos"

    fun perfil(onboarding: Boolean = false) = "perfil?onboarding=$onboarding"
    fun contactos(onboarding: Boolean = false) = "contactos?onboarding=$onboarding"
    fun editarContacto(id: Long?) = "contacto/${id ?: NUEVO}"
    fun detalleEvento(id: Long) = "evento/$id"

    const val NUEVO = -1L
}

private data class Pestania(val ruta: String, val destino: String, val titulo: String, val icono: ImageVector)

private val pestanias = listOf(
    Pestania(Rutas.INICIO, Rutas.INICIO, "Inicio", Icons.Filled.Home),
    Pestania(Rutas.CONTACTOS, Rutas.contactos(), "Contactos", Icons.Filled.Person),
    Pestania(Rutas.HISTORIAL, Rutas.HISTORIAL, "Historial", Icons.AutoMirrored.Filled.List),
    Pestania(Rutas.AJUSTES, Rutas.AJUSTES, "Ajustes", Icons.Filled.Settings),
)

/**
 * Grafo de navegación. Primer uso: Bienvenida y permisos → Perfil → Contactos → Inicio.
 * La pantalla "¿Te caíste?" no está acá: la abre el servicio en AlertaActivity.
 */
@Composable
fun EstoyBienNavHost(destinoInicial: String, navController: NavHostController = rememberNavController()) {
    val entrada by navController.currentBackStackEntryAsState()
    val rutaActual = entrada?.destination?.route
    val esOnboarding = entrada?.arguments?.getBoolean("onboarding") == true
    val mostrarBarra = pestanias.any { it.ruta == rutaActual } && !esOnboarding

    Scaffold(
        // Cada pantalla maneja sus propios márgenes del sistema con su Scaffold.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (mostrarBarra) {
                NavigationBar {
                    pestanias.forEach { pestania ->
                        NavigationBarItem(
                            selected = rutaActual == pestania.ruta,
                            onClick = {
                                navController.navigate(pestania.destino) {
                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(pestania.icono, contentDescription = null) },
                            label = { Text(pestania.titulo) },
                        )
                    }
                }
            }
        },
    ) { relleno ->
        NavHost(
            navController = navController,
            startDestination = destinoInicial,
            modifier = Modifier.padding(relleno).consumeWindowInsets(relleno),
        ) {
            composable(Rutas.BIENVENIDA) {
                PermisosScreen(
                    esBienvenida = true,
                    onContinuar = { navController.navigate(Rutas.perfil(onboarding = true)) },
                )
            }
            composable(Rutas.PERMISOS) {
                PermisosScreen(esBienvenida = false, onContinuar = { navController.popBackStack() })
            }
            composable(
                Rutas.PERFIL,
                arguments = listOf(navArgument("onboarding") { type = NavType.BoolType; defaultValue = false }),
            ) { backStack ->
                val onboarding = backStack.arguments?.getBoolean("onboarding") == true
                PerfilScreen(
                    onboarding = onboarding,
                    onGuardado = {
                        if (onboarding) {
                            navController.navigate(Rutas.contactos(onboarding = true))
                        } else {
                            navController.popBackStack()
                        }
                    },
                    onVolver = { navController.popBackStack() },
                )
            }
            composable(
                Rutas.CONTACTOS,
                arguments = listOf(navArgument("onboarding") { type = NavType.BoolType; defaultValue = false }),
            ) { backStack ->
                ContactosScreen(
                    onboarding = backStack.arguments?.getBoolean("onboarding") == true,
                    onEditar = { id -> navController.navigate(Rutas.editarContacto(id)) },
                    onTerminarOnboarding = {
                        navController.navigate(Rutas.INICIO) {
                            popUpTo(navController.graph.id) { inclusive = true }
                        }
                    },
                )
            }
            composable(
                Rutas.EDITAR_CONTACTO,
                arguments = listOf(navArgument("id") { type = NavType.LongType }),
            ) {
                EditarContactoScreen(onVolver = { navController.popBackStack() })
            }
            composable(Rutas.INICIO) {
                InicioScreen(
                    onAgregarContacto = { navController.navigate(Rutas.editarContacto(null)) },
                    onEditarPerfil = { navController.navigate(Rutas.perfil()) },
                    onVerPermisos = { navController.navigate(Rutas.PERMISOS) },
                )
            }
            composable(Rutas.HISTORIAL) {
                HistorialScreen(onVerEvento = { id -> navController.navigate(Rutas.detalleEvento(id)) })
            }
            composable(
                Rutas.DETALLE_EVENTO,
                arguments = listOf(navArgument("id") { type = NavType.LongType }),
            ) {
                DetalleEventoScreen(onVolver = { navController.popBackStack() })
            }
            composable(Rutas.AJUSTES) {
                AjustesScreen(
                    onEditarPerfil = { navController.navigate(Rutas.perfil()) },
                    onVerPermisos = { navController.navigate(Rutas.PERMISOS) },
                )
            }
        }
    }
}
