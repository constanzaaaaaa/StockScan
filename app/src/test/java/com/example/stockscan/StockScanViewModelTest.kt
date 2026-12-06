package com.example.stockscan

import com.example.stockscan.model.*
import com.example.stockscan.repository.*
import com.example.stockscan.viewmodel.StockScanViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import org.junit.*
import org.junit.Assert.*

@OptIn(ExperimentalCoroutinesApi::class)
class StockScanViewModelTest {
    private lateinit var dispatcher: kotlinx.coroutines.test.TestDispatcher
    private lateinit var repo: Memoria
    private lateinit var vm: StockScanViewModel
    private class Memoria : StockScanRepository {
        var datos = InventarioPersistido(DatosDemo.tiendas, DatosDemo.productos, DatosDemo.existencias, emptyList(), emptyList())
        var escrituras = 0
        var fallar = false
        override suspend fun cargarInventario() = datos
        override suspend fun guardarInventario(datos: InventarioPersistido) {
            if (fallar) error("Sin conexión")
            this.datos = datos
            escrituras++
        }
    }
    @Before fun preparar() {
        dispatcher = StandardTestDispatcher()
        Dispatchers.setMain(dispatcher)
        repo = Memoria()
        vm = StockScanViewModel(repo)
        dispatcher.scheduler.runCurrent()
    }
    @After fun terminar() { Dispatchers.resetMain() }
    private fun operador() {
        vm.establecerSesion(Perfil.OPERADOR, "OP-007", "Operador de prueba")
        assertTrue(vm.seleccionarTienda("T-01"))
        vm.seleccionarProducto("P-001")
    }
    private fun movimientoPersisteYRechazaSalidaInvalida() {
        operador()
        vm.onCantidadMovimiento("12")
        assertTrue(vm.registrarMovimiento())
        dispatcher.scheduler.runCurrent()
        assertEquals(20, repo.datos.existencias.first { it.tiendaId == "T-01" && it.codigoInterno == "P-001" }.cantidad)
        assertEquals(1, repo.datos.movimientos.size)
        vm.onTipoMovimiento(TipoMovimiento.SALIDA)
        vm.onCantidadMovimiento("21")
        assertFalse(vm.registrarMovimiento())
        assertEquals(1, repo.escrituras)
    }
    private fun conteoNoPersisteHastaConfirmar() {
        operador()
        assertTrue(vm.iniciarConteo())
        vm.fijarCantidad("P-001", "6")
        assertFalse(vm.revisarConteo())
        assertTrue(vm.leerEnConteo("2015"))
        vm.fijarCantidad("P-002", "24")
        vm.fijarCantidad("P-003", "40")
        assertTrue(vm.revisarConteo())
        assertEquals(0, repo.escrituras)
        assertTrue(vm.confirmarConteo())
        dispatcher.scheduler.runCurrent()
        assertEquals(7, repo.datos.existencias.first { it.tiendaId == "T-01" && it.codigoInterno == "P-001" }.cantidad)
        assertEquals(TipoMovimiento.CONTEO, repo.datos.movimientos.single().tipo)
        assertEquals(TipoAlerta.DESCALCE, repo.datos.alertas.single().tipo)
    }
    private fun cancelarConteoNoCambiaStock() {
        operador()
        vm.iniciarConteo()
        vm.fijarCantidad("P-001", "0")
        vm.cancelarConteo()
        assertNull(vm.uiState.value.conteo)
        assertEquals(0, repo.escrituras)
    }
    private fun crudGerencialSinEliminarHistorial() {
        vm.establecerSesion(Perfil.GERENCIAL, "GE-001", "Gerencia de prueba")
        assertFalse(vm.guardarProducto("", "X", "1234", "Test", "", "1"))
        assertFalse(vm.guardarProducto("", "Nuevo", "2015", "Test", "", "1"))
        assertTrue(vm.guardarProducto("", "Nuevo", "1234", "Test", "", "1"))
        dispatcher.scheduler.runCurrent()
        val id = repo.datos.productos.last().codigoInterno
        assertTrue(vm.guardarProducto(id, "Editado", "1234", "Test", "", "2"))
        dispatcher.scheduler.runCurrent()
        assertEquals("Editado", repo.datos.productos.last().nombre)
        assertFalse(vm.eliminarProducto("P-001"))
        assertTrue(vm.eliminarProducto(id))
        dispatcher.scheduler.runCurrent()
        assertEquals(3, repo.datos.productos.size)
        assertTrue(vm.cambiarEstadoTienda("T-04"))
        dispatcher.scheduler.runCurrent()
        assertTrue(repo.datos.tiendas.last().habilitada)
    }
    private fun bodegaGestionaAlertasSinSumarStock() {
        vm.establecerSesion(Perfil.BODEGA, "EB-001", "Encargado de bodega")
        assertFalse(vm.seleccionarTienda("T-04"))
        assertTrue(vm.seleccionarTienda("T-01"))
        assertFalse(vm.declararReposicion("P-001", ""))
        assertTrue(vm.declararReposicion("P-001", "Pedido"))
        dispatcher.scheduler.runCurrent()
        assertEquals(DatosDemo.existencias, repo.datos.existencias)
        vm.resolverAlerta(repo.datos.alertas.single().id)
        dispatcher.scheduler.runCurrent()
        assertTrue(repo.datos.alertas.single().resuelta)
    }
    private fun falloPersisteSinModificarStock() {
        operador()
        repo.fallar = true
        vm.onCantidadMovimiento("2")
        assertTrue(vm.registrarMovimiento())
        dispatcher.scheduler.runCurrent()
        assertEquals(8, vm.uiState.value.stockDe(DatosDemo.productos.first()))
        assertFalse(vm.uiState.value.guardando)
        assertEquals(0, repo.escrituras)
    }
    private fun recargaDatosDeOtraSesion() {
        operador()
        repo.datos = repo.datos.copy(existencias = repo.datos.existencias.map {
            if (it.tiendaId == "T-01" && it.codigoInterno == "P-001") it.copy(cantidad = 25) else it
        })
        vm.recargarInventario()
        dispatcher.scheduler.runCurrent()
        assertEquals(25, vm.uiState.value.stockDe(DatosDemo.productos.first()))
        assertTrue(vm.iniciarConteo())
        vm.recargarInventario()
        assertNotNull(vm.uiState.value.conteo)
    }
    private fun busquedaYPermisos() {
        operador()
        vm.onCodigoManualChange("20x15")
        assertTrue(vm.buscarCodigo())
        assertEquals("P-001", vm.uiState.value.productoId)
        assertFalse(vm.guardarProducto("", "Nuevo", "1234", "Test", "", "1"))
        vm.codigoEscaneado("999")
        assertNotNull(vm.uiState.value.mensaje)
        vm.onBusquedaChange("Taza")
        assertEquals(1, vm.uiState.value.productosFiltrados().size)
        vm.cerrarSesion()
        assertNull(vm.uiState.value.tiendaId)
    }
    private fun seleccionYCodigoRechazanDatosInvalidos() {
        assertFalse(vm.seleccionarTienda("T-404"))
        assertFalse(vm.seleccionarTienda("T-04"))
        assertFalse(vm.buscarCodigo())
        vm.onCodigoManualChange("20A15")
        assertEquals("2015", vm.uiState.value.codigoManual)
        assertTrue(vm.buscarCodigo())
        assertEquals("P-001", vm.uiState.value.productoId)
        assertFalse(vm.codigoEscaneado("999999"))
        assertEquals("Producto no encontrado; revisa el código", vm.uiState.value.mensaje)
    }

    private fun conteoRechazaLecturaSinSesionYDespuesDeBloquearse() {
        operador()
        assertFalse(vm.leerEnConteo("2015"))
        assertTrue(vm.iniciarConteo())
        assertFalse(vm.leerEnConteo("999"))
        assertTrue(vm.leerEnConteo("2015"))
        vm.fijarCantidad("P-002", "24")
        vm.fijarCantidad("P-003", "40")
        assertTrue(vm.revisarConteo())
        assertFalse(vm.leerEnConteo("2015"))
        vm.fijarCantidad("P-001", "9")
        assertEquals(1, vm.uiState.value.conteo?.contados?.get("P-001"))
    }

    private fun conteoDetectaCambiosExternosAntesDeConfirmar() {
        operador()
        assertTrue(vm.iniciarConteo())
        vm.fijarCantidad("P-001", "9")
        vm.fijarCantidad("P-002", "24")
        vm.fijarCantidad("P-003", "40")
        assertTrue(vm.revisarConteo())
        // Simula una modificación de stock desde otra operación mientras el conteo está abierto.
        vm.onCantidadMovimiento("2")
        assertTrue(vm.registrarMovimiento())
        dispatcher.scheduler.runCurrent()
        assertFalse(vm.confirmarConteo())
        assertEquals("El stock cambió durante el conteo; cancela y vuelve a contar", vm.uiState.value.mensaje)
        assertEquals(1, repo.escrituras)
        assertEquals(10, repo.datos.existencias.first { it.tiendaId == "T-01" && it.codigoInterno == "P-001" }.cantidad)
    }

    private fun bodegaNoPuedeGestionarAlertasDeOtraTiendaNiProductosInexistentes() {
        vm.establecerSesion(Perfil.OPERADOR, "OP-007", "Operador")
        assertFalse(vm.declararReposicion("P-001", "Pedido"))
        vm.establecerSesion(Perfil.BODEGA, "EB-001", "Bodega")
        assertFalse(vm.declararReposicion("P-404", "Pedido"))
        assertFalse(vm.declararReposicion("P-001", "   "))
        assertFalse(vm.cambiarEstadoTienda("T-04"))
        vm.resolverAlerta(1)
        assertTrue(repo.datos.alertas.isEmpty())
        assertFalse(vm.eliminarProducto("P-404"))
    }

    private fun catalogoValidaBarrasCategoriaMinimoYDuplicados() {
        vm.establecerSesion(Perfil.GERENCIAL, "GE-001", "Gerencia")
        assertFalse(vm.guardarProducto("", "Producto nuevo", "abc", "Test", "", "1"))
        assertFalse(vm.guardarProducto("", "Producto nuevo", "1234", "", "", "1"))
        assertFalse(vm.guardarProducto("", "Producto nuevo", "1234", "Test", "", "-1"))
        assertFalse(vm.guardarProducto("", "Producto nuevo", "2015", "Test", "", "1"))
        assertFalse(vm.guardarProducto("P-404", "Producto nuevo", "1234", "Test", "", "1"))
        assertFalse(vm.eliminarProducto("P-404"))
        assertEquals(0, repo.escrituras)
    }

    private fun perfilDeTrasladosNoPuedeEjecutarAccionesDeOperadorOGerencia() {
        vm.establecerSesion(Perfil.TRASLADOS, "ET-001", "Traslados")
        assertTrue(vm.seleccionarTienda("T-01"))
        assertFalse(vm.registrarMovimiento())
        assertFalse(vm.iniciarConteo())
        assertFalse(vm.cambiarEstadoTienda("T-04"))
        assertFalse(vm.guardarProducto("", "Nuevo producto", "1234", "Test", "", "1"))
        assertEquals(0, repo.escrituras)
    }

    // Casos agrupados por funcionalidad. Cada subescenario conserva sus aserciones.
    @Test
    fun movimientosPersistenYSeRecuperanAnteFallos() {
        movimientoPersisteYRechazaSalidaInvalida()
        terminar()
        preparar()
        falloPersisteSinModificarStock()
        terminar()
        preparar()
        recargaDatosDeOtraSesion()
    }

    @Test
    fun cicloDeConteoConfirmaCancelaYDetectaConflictos() {
        conteoNoPersisteHastaConfirmar()
        terminar()
        preparar()
        cancelarConteoNoCambiaStock()
        terminar()
        preparar()
        conteoRechazaLecturaSinSesionYDespuesDeBloquearse()
        terminar()
        preparar()
        conteoDetectaCambiosExternosAntesDeConfirmar()
    }

    @Test
    fun perfilesBusquedasYAlertasRespetanPermisos() {
        busquedaYPermisos()
        terminar()
        preparar()
        seleccionYCodigoRechazanDatosInvalidos()
        terminar()
        preparar()
        bodegaGestionaAlertasSinSumarStock()
        terminar()
        preparar()
        bodegaNoPuedeGestionarAlertasDeOtraTiendaNiProductosInexistentes()
        terminar()
        preparar()
        perfilDeTrasladosNoPuedeEjecutarAccionesDeOperadorOGerencia()
    }

    @Test
    fun catalogoGerencialValidaYCompletaCrud() {
        crudGerencialSinEliminarHistorial()
        terminar()
        preparar()
        catalogoValidaBarrasCategoriaMinimoYDuplicados()
    }
}
