package com.example.stockscan.ui.screens.home

// Indicadores para GERENCIAL; agrega existencias, tiendas, productos, movimientos y alertas del ViewModel.

import com.example.stockscan.ui.components.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import com.example.stockscan.remote.ReporteRemoto
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.example.stockscan.model.Perfil
import com.example.stockscan.navigation.Destinos
import com.example.stockscan.viewmodel.StockScanViewModel

/** Muestra un resumen agregado; no exporta archivos ni consulta un servidor. */
@Composable
fun ReportesView(navController: NavController, viewModel: StockScanViewModel) {
    val e by viewModel.uiState.collectAsStateWithLifecycle()

    val scope = rememberCoroutineScope()
    var reportes by remember { mutableStateOf<List<ReporteRemoto>>(emptyList()) }
    var mensaje by remember { mutableStateOf("") }
    var cargando by remember { mutableStateOf(false) }

    Pantalla(navController, viewModel, "Reportes") {
        if (e.perfil != Perfil.GERENCIAL) {
            Text("Acceso exclusivo de gerencia")
            return@Pantalla
        }

        /** Calcula indicadores solo para las tiendas habilitadas. */
        val tiendasActivas = e.tiendas.filter { it.habilitada }
        val totalUnidades = tiendasActivas.sumOf { e.totalUnidades(it.id) }
        val alertasActivas = e.alertasActivas().size

        Seccion("Resumen general")
        Tarjeta(
            "$totalUnidades unidades disponibles",
            "${tiendasActivas.size} tiendas habilitadas · ${e.productos.size} productos registrados"
        )
        Tarjeta(
            "${e.movimientos.size} movimientos registrados",
            "Entradas, salidas, ajustes y diferencias de conteo de esta sesión"
        )
        Tarjeta(
            "$alertasActivas alertas activas",
            "${e.alertasMinimo().size} alertas automáticas por stock mínimo"
        )

        Seccion("Stock por tienda")
        tiendasActivas.forEach { tienda ->
            val bajoMinimo = e.productos.count { producto ->
                e.stockDe(producto, tienda.id) <= producto.stockMinimo
            }
            Tarjeta(
                tienda.nombre,
                "${e.totalUnidades(tienda.id)} unidades · $bajoMinimo productos en mínimo o bajo"
            )
        }

        Accion("Consultar historial de movimientos", {
            navController.irA(Destinos.Historial.ruta)
        })
        Text("Este reporte permite consultar los indicadores generales de inventario.")
        if (e.persistencia.startsWith("REMOTO")) {
            Seccion("Reportes remotos")
            Accion("Generar reporte en servidor", {
                cargando = true
                scope.launch {
                    try {
                        viewModel.generarReporte()
                        reportes = viewModel.listarReportes()
                        mensaje = "Reporte guardado"
                    } catch (error: CancellationException) { throw error }
                    catch (error: Exception) { mensaje = "No se pudo generar el reporte" }
                    finally { cargando = false }
                }
            }, habilitado = !cargando && !e.guardando && e.inventarioListo)
            Accion("Consultar reportes guardados", {
                cargando = true
                scope.launch {
                    try {
                        reportes = viewModel.listarReportes()
                        mensaje = if (reportes.isEmpty()) "Aún no hay reportes" else "Reportes recuperados"
                    } catch (error: CancellationException) { throw error }
                    catch (error: Exception) { mensaje = "No se pudo consultar el servicio de reportes" }
                    finally { cargando = false }
                }
            }, habilitado = !cargando && !e.guardando && e.inventarioListo)
            Text(mensaje)
            reportes.forEach { r -> Tarjeta("Reporte #${r.id} · ${r.fecha}", "${r.unidades} unidades · ${r.productos} productos · ${r.tiendas} tiendas") }
        } else Text("Modo local: los reportes remotos requieren el servidor.")
    }
}
