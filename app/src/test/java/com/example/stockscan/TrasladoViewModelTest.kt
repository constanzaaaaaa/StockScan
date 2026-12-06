package com.example.stockscan

import com.example.stockscan.model.*
import com.example.stockscan.repository.InventarioPersistido
import com.example.stockscan.repository.StockScanRepository
import com.example.stockscan.viewmodel.StockScanViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TrasladoViewModelTest {
    private lateinit var dispatcher: kotlinx.coroutines.test.TestDispatcher
    private lateinit var repository: Memoria
    private lateinit var viewModel: StockScanViewModel

    private class Memoria : StockScanRepository {
        var datos = InventarioPersistido(
            DatosDemo.tiendas, DatosDemo.productos, DatosDemo.existencias, emptyList(), emptyList()
        )
        var escrituras = 0
        var fallar = false

        override suspend fun cargarInventario() = datos
        override suspend fun guardarInventario(datos: InventarioPersistido) {
            if (fallar) error("Sin conexión")
            this.datos = datos
            escrituras++
        }
    }

    @Before
    fun preparar() {
        dispatcher = StandardTestDispatcher()
        Dispatchers.setMain(dispatcher)
        repository = Memoria()
        viewModel = StockScanViewModel(repository)
        dispatcher.scheduler.runCurrent()
        viewModel.establecerSesion(Perfil.TRASLADOS, "ET-001", "Encargado de traslados")
    }

    @After
    fun terminar() {
        Dispatchers.resetMain()
    }

    private fun prepararTraslado(origen: String = "T-01", destino: String = "T-02", cantidad: String = "3") {
        viewModel.onTrasladoOrigenChange(origen)
        viewModel.onTrasladoDestinoChange(destino)
        viewModel.onTrasladoProductoChange("P-001")
        viewModel.onTrasladoCantidadChange(cantidad)
    }

    private fun trasladoActualizaOrigenDestinoYRegistraDosMovimientos() {
        prepararTraslado()
        assertNull(viewModel.errorTraslado())
        assertTrue(viewModel.registrarTraslado())
        dispatcher.scheduler.runCurrent()

        assertEquals(5, repository.datos.existencias.first {
            it.tiendaId == "T-01" && it.codigoInterno == "P-001"
        }.cantidad)
        assertEquals(39, repository.datos.existencias.first {
            it.tiendaId == "T-02" && it.codigoInterno == "P-001"
        }.cantidad)
        assertEquals(2, repository.datos.movimientos.size)
        assertTrue(repository.datos.movimientos.any {
            it.tipo == TipoMovimiento.SALIDA && it.cantidad == -3 && it.tiendaId == "T-01"
        })
        assertTrue(repository.datos.movimientos.any {
            it.tipo == TipoMovimiento.ENTRADA && it.cantidad == 3 && it.tiendaId == "T-02"
        })
        assertEquals(
            repository.datos.movimientos[0].motivo.substringBefore(" · "),
            repository.datos.movimientos[1].motivo.substringBefore(" · ")
        )
        assertEquals("", viewModel.uiState.value.trasladoCantidad)
        assertNull(viewModel.uiState.value.trasladoProductoId)
    }

    private fun rechazaMismoOrigenYDestinoYStockInsuficiente() {
        prepararTraslado(origen = "T-01", destino = "T-01", cantidad = "2")
        assertEquals("El origen y el destino deben ser diferentes", viewModel.errorTraslado())
        assertFalse(viewModel.registrarTraslado())
        prepararTraslado(origen = "T-01", destino = "T-02", cantidad = "9")
        assertTrue(viewModel.errorTraslado()?.startsWith("Stock insuficiente") == true)
        assertFalse(viewModel.registrarTraslado())
        assertEquals(0, repository.escrituras)
    }

    private fun rechazaTiendaDeshabilitadaYCantidadCero() {
        prepararTraslado(origen = "T-01", destino = "T-04", cantidad = "2")
        assertEquals("La tienda de destino está deshabilitada", viewModel.errorTraslado())
        assertFalse(viewModel.registrarTraslado())
        prepararTraslado(origen = "T-01", destino = "T-02", cantidad = "0")
        assertEquals("La cantidad debe ser mayor que cero", viewModel.errorTraslado())
        assertFalse(viewModel.registrarTraslado())
        assertEquals(0, repository.escrituras)
    }

    private fun soloElPerfilDeTrasladosPuedeRegistrar() {
        viewModel.establecerSesion(Perfil.OPERADOR, "OP-007", "Operador de prueba")
        prepararTraslado()
        assertEquals("Acción exclusiva del encargado de traslados", viewModel.errorTraslado())
        assertFalse(viewModel.registrarTraslado())
        assertEquals(0, repository.escrituras)
    }

    private fun siFallaPersistenciaSeRestauraElStockDeAmbasTiendas() {
        prepararTraslado()
        repository.fallar = true
        assertTrue(viewModel.registrarTraslado())
        dispatcher.scheduler.runCurrent()

        assertEquals(8, viewModel.uiState.value.stockDe(DatosDemo.productos.first(), "T-01"))
        assertEquals(36, viewModel.uiState.value.stockDe(DatosDemo.productos.first(), "T-02"))
        assertTrue(viewModel.uiState.value.movimientos.isEmpty())
        assertFalse(viewModel.uiState.value.guardando)
        assertEquals(0, repository.escrituras)
    }

    // Casos agrupados por funcionalidad. Cada subescenario conserva sus aserciones.
    @Test
    fun trasladoPersisteDosMovimientosORevierteAnteFallo() {
        trasladoActualizaOrigenDestinoYRegistraDosMovimientos()
        terminar()
        preparar()
        siFallaPersistenciaSeRestauraElStockDeAmbasTiendas()
    }

    @Test
    fun trasladoRechazaDatosInvalidosYRolesSinPermiso() {
        rechazaMismoOrigenYDestinoYStockInsuficiente()
        terminar()
        preparar()
        rechazaTiendaDeshabilitadaYCantidadCero()
        terminar()
        preparar()
        soloElPerfilDeTrasladosPuedeRegistrar()
    }
}
