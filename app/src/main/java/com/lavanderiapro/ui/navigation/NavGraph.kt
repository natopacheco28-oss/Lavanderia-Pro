package com.lavanderiapro.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.lavanderiapro.ui.screens.ajustes.AjustesScreen
import com.lavanderiapro.ui.screens.caja.CajaScreen
import com.lavanderiapro.ui.screens.detalle.DetalleOrdenScreen
import com.lavanderiapro.ui.screens.impresora.ImpresoraScreen
import com.lavanderiapro.ui.screens.inicio.InicioScreen
import com.lavanderiapro.ui.screens.nueva.NuevaOrdenScreen
import com.lavanderiapro.ui.screens.ordenes.OrdenesScreen
import com.lavanderiapro.ui.screens.precios.PreciosScreen
import com.lavanderiapro.ui.screens.respaldo.RespaldoScreen
import com.lavanderiapro.ui.util.abrirWhatsApp

@Composable
fun LavanderiaNavGraph(
    navController: NavHostController = rememberNavController(),
) {
    val contexto = LocalContext.current

    NavHost(navController = navController, startDestination = RutaInicio) {

        composable<RutaInicio> {
            InicioScreen(
                alNuevaOrden = { navController.navigate(RutaNuevaOrden) },
                alPendientes = { navController.navigate(RutaOrdenes(FILTRO_PENDIENTES)) },
                alListas = { navController.navigate(RutaOrdenes(FILTRO_LISTAS)) },
                alHistorial = { navController.navigate(RutaOrdenes(FILTRO_HISTORIAL)) },
                alCaja = { navController.navigate(RutaCaja) },
                alAjustes = { navController.navigate(RutaAjustes) },
            )
        }

        composable<RutaNuevaOrden> {
            NuevaOrdenScreen(
                alVolver = { navController.popBackStack() },
                alVerOrden = { folio ->
                    navController.navigate(RutaDetalleOrden(folio)) {
                        popUpTo(RutaNuevaOrden) { inclusive = true }
                    }
                },
                alWhatsApp = { texto, _ -> abrirWhatsApp(contexto, null, texto) },
            )
        }

        composable<RutaOrdenes> { entrada ->
            val ruta = entrada.toRoute<RutaOrdenes>()
            OrdenesScreen(
                filtroInicial = ruta.filtro,
                alVolver = { navController.popBackStack() },
                alDetalle = { id -> navController.navigate(RutaDetalleOrden(id)) },
            )
        }

        composable<RutaDetalleOrden> { entrada ->
            val ruta = entrada.toRoute<RutaDetalleOrden>()
            DetalleOrdenScreen(
                idOrden = ruta.id,
                alVolver = { navController.popBackStack() },
                alWhatsApp = { texto, telefono -> abrirWhatsApp(contexto, telefono, texto) },
            )
        }

        composable<RutaCaja> {
            CajaScreen(
                alVolver = { navController.popBackStack() },
                alDetalle = { id -> navController.navigate(RutaDetalleOrden(id)) },
            )
        }

        composable<RutaAjustes> {
            AjustesScreen(
                alVolver = { navController.popBackStack() },
                alPrecios = { navController.navigate(RutaPrecios) },
                alImpresora = { navController.navigate(RutaImpresora) },
                alRespaldo = { navController.navigate(RutaRespaldo) },
            )
        }

        composable<RutaPrecios> {
            PreciosScreen(alVolver = { navController.popBackStack() })
        }

        composable<RutaImpresora> {
            ImpresoraScreen(alVolver = { navController.popBackStack() })
        }

        composable<RutaRespaldo> {
            RespaldoScreen(alVolver = { navController.popBackStack() })
        }
    }
}
