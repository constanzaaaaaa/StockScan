package com.example.stockscan.navigation

// Grafo de navegación: conecta cada ruta de Destinos con la pantalla que corresponde.

import androidx.compose.runtime.Composable
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.core.tween
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.stockscan.ui.screens.auth.LoginView
import com.example.stockscan.ui.screens.auth.RegistroView
import com.example.stockscan.ui.screens.auth.RecuperacionView
import com.example.stockscan.ui.screens.auth.PerfilView
import com.example.stockscan.viewmodel.AuthViewModel
import com.example.stockscan.ui.screens.home.InicioView
import com.example.stockscan.ui.screens.home.ReportesView
import com.example.stockscan.ui.screens.home.ResumenView
import com.example.stockscan.ui.screens.inventory.AlertasView
import com.example.stockscan.ui.screens.inventory.ConteoView
import com.example.stockscan.ui.screens.inventory.EscanearView
import com.example.stockscan.ui.screens.inventory.HistorialView
import com.example.stockscan.ui.screens.inventory.MovimientoView
import com.example.stockscan.ui.screens.inventory.ResumenConteoView
import com.example.stockscan.ui.screens.inventory.TiendasView
import com.example.stockscan.ui.screens.inventory.TrasladosView
import com.example.stockscan.ui.screens.products.DetalleView
import com.example.stockscan.ui.screens.products.GestionProductoView
import com.example.stockscan.ui.screens.products.GestionView
import com.example.stockscan.ui.screens.products.ProductosView
import com.example.stockscan.viewmodel.StockScanViewModel

/** Registra las rutas y comparte el mismo ViewModel con todas las pantallas. */
@Composable
fun StockScanNavHost(viewModel: StockScanViewModel, authViewModel: AuthViewModel) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = Destinos.Login.ruta,
        enterTransition = { fadeIn(tween(220)) + slideInHorizontally(tween(220)) { it / 12 } },
        exitTransition = { fadeOut(tween(180)) + slideOutHorizontally(tween(180)) { -it / 12 } },
        popEnterTransition = { fadeIn(tween(220)) + slideInHorizontally(tween(220)) { -it / 12 } },
        popExitTransition = { fadeOut(tween(180)) + slideOutHorizontally(tween(180)) { it / 12 } }
    ) {
        composable(Destinos.Login.ruta) { LoginView(navController, viewModel, authViewModel) }
        composable(Destinos.Registro.ruta) { RegistroView(navController, viewModel, authViewModel) }
        composable(Destinos.Recuperacion.ruta) { RecuperacionView(navController, authViewModel) }
        composable(Destinos.PerfilUsuario.ruta) { PerfilView(navController, viewModel, authViewModel) }
        composable(Destinos.Tiendas.ruta) { TiendasView(navController, viewModel) }
        composable(Destinos.Inicio.ruta) { InicioView(navController, viewModel, authViewModel) }
        composable(Destinos.Escanear.ruta) { EscanearView(navController, viewModel) }
        composable(Destinos.Productos.ruta) { ProductosView(navController, viewModel) }
        composable(Destinos.Detalle.ruta) { DetalleView(navController, viewModel) }
        composable(Destinos.Movimiento.ruta) { MovimientoView(navController, viewModel) }
        composable(Destinos.Conteo.ruta) { ConteoView(navController, viewModel) }
        composable(Destinos.ResumenConteo.ruta) { ResumenConteoView(navController, viewModel) }
        composable(Destinos.Alertas.ruta) { AlertasView(navController, viewModel) }
        composable(Destinos.Historial.ruta) { HistorialView(navController, viewModel) }
        composable(Destinos.Resumen.ruta) { ResumenView(navController, viewModel) }
        composable(Destinos.Gestion.ruta) { GestionView(navController, viewModel) }
        composable(Destinos.GestionProducto.ruta) { GestionProductoView(navController, viewModel) }
        composable(Destinos.Reportes.ruta) { ReportesView(navController, viewModel) }
        composable(Destinos.Traslados.ruta) { TrasladosView(navController, viewModel) }
    }
}
