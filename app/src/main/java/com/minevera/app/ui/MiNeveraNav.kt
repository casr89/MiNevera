package com.minevera.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.minevera.app.data.Repositorio

object Rutas {
    const val NEVERA = "nevera"
    const val ANADIR = "anadir"
    const val AJUSTES = "ajustes"
    const val DETALLE = "detalle/{id}"
    const val EDITAR = "editar/{id}"
    const val CHATGPT = "chatgpt/{id}/{nuevo}"

    fun detalle(id: String) = "detalle/$id"
    fun editar(id: String) = "editar/$id"
    fun chatgpt(id: String, nuevo: Boolean) = "chatgpt/$id/$nuevo"
}

@Composable
fun MiNeveraNav(
    repositorio: Repositorio,
    alimentoDesdeAviso: String? = null,
    onAvisoConsumido: () -> Unit = {}
) {
    val navController = rememberNavController()
    val estado by repositorio.estado.collectAsStateWithLifecycle()

    // Si la app se ha abierto desde una notificación, ir directo al detalle de ese alimento.
    LaunchedEffect(alimentoDesdeAviso) {
        val id = alimentoDesdeAviso ?: return@LaunchedEffect
        if (repositorio.obtener(id) != null) {
            navController.navigate(Rutas.detalle(id)) { launchSingleTop = true }
        }
        onAvisoConsumido()
    }

    NavHost(navController = navController, startDestination = Rutas.NEVERA) {

        composable(Rutas.NEVERA) {
            PantallaNevera(
                alimentos = estado.alimentos,
                repositorio = repositorio,
                onAnadir = { navController.navigate(Rutas.ANADIR) { launchSingleTop = true } },
                onAbrirAlimento = { id -> navController.navigate(Rutas.detalle(id)) { launchSingleTop = true } },
                onAjustes = { navController.navigate(Rutas.AJUSTES) { launchSingleTop = true } }
            )
        }

        composable(Rutas.ANADIR) {
            PantallaAnadir(
                alimentoExistente = null,
                repositorio = repositorio,
                onVolver = { navController.popBackStack() },
                onGuardadoNuevo = { id, pedirInfo ->
                    if (pedirInfo) {
                        navController.navigate(Rutas.chatgpt(id, true)) {
                            popUpTo(Rutas.ANADIR) { inclusive = true }
                        }
                    } else {
                        navController.popBackStack(Rutas.NEVERA, inclusive = false)
                    }
                },
                onGuardadoEdicion = { navController.popBackStack() }
            )
        }

        composable(
            route = Rutas.EDITAR,
            arguments = listOf(navArgument("id") { type = NavType.StringType })
        ) { entrada ->
            val id = entrada.arguments?.getString("id").orEmpty()
            val alimento = estado.alimentos.firstOrNull { it.id == id }
            if (alimento == null) {
                FondoNevera {}
            } else {
                PantallaAnadir(
                    alimentoExistente = alimento,
                    repositorio = repositorio,
                    onVolver = { navController.popBackStack() },
                    onGuardadoNuevo = { _, _ -> navController.popBackStack() },
                    onGuardadoEdicion = { navController.popBackStack() }
                )
            }
        }

        composable(
            route = Rutas.DETALLE,
            arguments = listOf(navArgument("id") { type = NavType.StringType })
        ) { entrada ->
            val id = entrada.arguments?.getString("id").orEmpty()
            val alimento = estado.alimentos.firstOrNull { it.id == id }
            if (alimento == null) {
                FondoNevera {}
            } else {
                PantallaDetalle(
                    alimento = alimento,
                    repositorio = repositorio,
                    onVolver = { navController.popBackStack() },
                    onEditar = { navController.navigate(Rutas.editar(id)) { launchSingleTop = true } },
                    onPedirInfo = { navController.navigate(Rutas.chatgpt(id, false)) { launchSingleTop = true } },
                    onEliminado = { navController.popBackStack() }
                )
            }
        }

        composable(
            route = Rutas.CHATGPT,
            arguments = listOf(
                navArgument("id") { type = NavType.StringType },
                navArgument("nuevo") { type = NavType.BoolType }
            )
        ) { entrada ->
            val id = entrada.arguments?.getString("id").orEmpty()
            val nuevo = entrada.arguments?.getBoolean("nuevo") ?: false
            val alimento = estado.alimentos.firstOrNull { it.id == id }
            if (alimento == null) {
                FondoNevera {}
            } else {
                PantallaChatGPT(
                    alimento = alimento,
                    esNuevo = nuevo,
                    repositorio = repositorio,
                    onCerrar = {
                        if (nuevo) {
                            navController.popBackStack(Rutas.NEVERA, inclusive = false)
                        } else {
                            navController.popBackStack()
                        }
                    },
                    onInfoGuardada = {
                        if (nuevo) {
                            navController.navigate(Rutas.detalle(id)) {
                                popUpTo(Rutas.NEVERA) { inclusive = false }
                            }
                        } else {
                            navController.popBackStack()
                        }
                    }
                )
            }
        }

        composable(Rutas.AJUSTES) {
            PantallaAjustes(
                ajustes = estado.ajustes,
                repositorio = repositorio,
                onVolver = { navController.popBackStack() }
            )
        }
    }
}
