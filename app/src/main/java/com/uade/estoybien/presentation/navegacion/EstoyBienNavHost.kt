package com.uade.estoybien.presentation.navegacion

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.uade.estoybien.presentation.ajustes.AjustesScreen
import com.uade.estoybien.presentation.contactos.ContactosScreen
import com.uade.estoybien.presentation.contactos.EditarContactoScreen
import com.uade.estoybien.presentation.contactos.ElegirContactosScreen
import com.uade.estoybien.presentation.historial.DetalleEventoScreen
import com.uade.estoybien.presentation.historial.HistorialScreen
import com.uade.estoybien.presentation.inicio.InicioScreen
import com.uade.estoybien.presentation.perfil.PerfilScreen
import com.uade.estoybien.presentation.permisos.OnboardingScreen
import com.uade.estoybien.presentation.permisos.PermisosScreen

object Rutas {
    const val BIENVENIDA = "bienvenida"
    const val PERFIL = "perfil?onboarding={onboarding}"
    const val CONTACTOS = "contactos?onboarding={onboarding}"
    const val ELEGIR_CONTACTOS = "elegir-contactos?onboarding={onboarding}"
    const val EDITAR_CONTACTO = "contacto/{id}"
    const val INICIO = "inicio"
    const val HISTORIAL = "historial"
    const val DETALLE_EVENTO = "evento/{id}"
    const val AJUSTES = "ajustes"
    const val PERMISOS = "permisos"

    fun perfil(onboarding: Boolean = false) = "perfil?onboarding=$onboarding"
    fun contactos(onboarding: Boolean = false) = "contactos?onboarding=$onboarding"
    fun elegirContactos(onboarding: Boolean = false) = "elegir-contactos?onboarding=$onboarding"
    fun editarContacto(id: Long?) = "contacto/${id ?: NUEVO}"
    fun detalleEvento(id: Long) = "evento/$id"

    const val NUEVO = -1L
}

/**
 * Grafo de navegación. Primer uso: Bienvenida y permisos → Perfil → Elegir contactos → Inicio.
 * La pantalla "¿Estás bien?" no está acá: la abre el servicio en AlertaActivity.
 *
 * P-51: no hay barra inferior. Inicio es el centro y desde ahí se llega a todo; las demás
 * pantallas tienen flecha para volver. Menos opciones a la vista = menos carga para la persona.
 */
@Composable
fun EstoyBienNavHost(destinoInicial: String, navController: NavHostController = rememberNavController()) {
    val volver: () -> Unit = { navController.popBackStack() }

    NavHost(navController = navController, startDestination = destinoInicial) {
        composable(Rutas.BIENVENIDA) {
            OnboardingScreen(onTerminar = { navController.navigate(Rutas.perfil(onboarding = true)) })
        }
        composable(Rutas.PERMISOS) {
            PermisosScreen(onContinuar = { navController.popBackStack() })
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
                        navController.navigate(Rutas.elegirContactos(onboarding = true))
                    } else {
                        navController.popBackStack()
                    }
                },
                onVolver = { navController.popBackStack() },
            )
        }
        composable(
            Rutas.ELEGIR_CONTACTOS,
            arguments = listOf(navArgument("onboarding") { type = NavType.BoolType; defaultValue = false }),
        ) { backStack ->
            val onboarding = backStack.arguments?.getBoolean("onboarding") == true
            ElegirContactosScreen(
                onboarding = onboarding,
                onVolver = volver,
                onCargarAMano = { navController.navigate(Rutas.contactos(onboarding)) },
                onListo = {
                    if (onboarding) {
                        navController.navigate(Rutas.INICIO) {
                            popUpTo(navController.graph.id) { inclusive = true }
                        }
                    } else {
                        navController.popBackStack()
                    }
                },
            )
        }
        composable(
            Rutas.CONTACTOS,
            arguments = listOf(navArgument("onboarding") { type = NavType.BoolType; defaultValue = false }),
        ) { backStack ->
            ContactosScreen(
                onboarding = backStack.arguments?.getBoolean("onboarding") == true,
                onVolver = volver,
                onEditar = { id -> navController.navigate(Rutas.editarContacto(id)) },
                onElegirDeAgenda = { navController.navigate(Rutas.elegirContactos()) },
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
                onCambiarContactos = { navController.navigate(Rutas.contactos()) },
                onAbrirConfiguracion = { navController.navigate(Rutas.AJUSTES) },
                onVerHistorial = { navController.navigate(Rutas.HISTORIAL) },
                onVerPermisos = { navController.navigate(Rutas.PERMISOS) },
            )
        }
        composable(Rutas.HISTORIAL) {
            HistorialScreen(
                onVolver = volver,
                onVerEvento = { id -> navController.navigate(Rutas.detalleEvento(id)) },
            )
        }
        composable(
            Rutas.DETALLE_EVENTO,
            arguments = listOf(navArgument("id") { type = NavType.LongType }),
        ) {
            DetalleEventoScreen(onVolver = { navController.popBackStack() })
        }
        composable(Rutas.AJUSTES) {
            AjustesScreen(
                onVolver = volver,
                onEditarPerfil = { navController.navigate(Rutas.perfil()) },
                onVerPermisos = { navController.navigate(Rutas.PERMISOS) },
            )
        }
    }
}
