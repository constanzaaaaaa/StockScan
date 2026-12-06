package com.example.stockscan

import com.example.stockscan.model.*
import com.example.stockscan.remote.*
import com.example.stockscan.repository.*
import com.example.stockscan.viewmodel.StockScanViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.Assert.*
import java.io.IOException

/**
 * Casos complementarios para la lógica actual de evaluacion-4-5.
 * Se deben ejecutar en Gradle y revisar en JaCoCo; no representan cobertura aprobada por sí solos.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class StockScanPruebasAdicionalesTest {
    private lateinit var dispatcher: kotlinx.coroutines.test.TestDispatcher
    private val demo = InventarioPersistido(
        DatosDemo.tiendas, DatosDemo.productos, DatosDemo.existencias, emptyList(), emptyList()
    )

    private inner class Memoria : StockScanRepository {
        override val modo = "REMOTO · prueba"
        var datos = demo
        var errorCarga = false
        var errorGuardado = false
        var escrituras = 0

        override suspend fun cargarInventario(): InventarioPersistido {
            if (errorCarga) throw IOException("Sin conexión")
            return datos
        }

        override suspend fun guardarInventario(datos: InventarioPersistido) {
            if (errorGuardado) throw IOException("Sin conexión")
            this.datos = datos
            escrituras++
        }
    }

    @Before
    fun preparar() {
        dispatcher = StandardTestDispatcher()
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun terminar() {
        Dispatchers.resetMain()
    }

    private fun crear(repo: Memoria): StockScanViewModel = StockScanViewModel(repo).also {
        dispatcher.scheduler.runCurrent()
    }

    private fun operador(vm: StockScanViewModel) {
        vm.establecerSesion(Perfil.OPERADOR, "OP-007", "Operador de prueba")
        assertTrue(vm.seleccionarTienda("T-01"))
        vm.seleccionarProducto("P-001")
    }

    private fun recuperaInventarioTrasFalloInicial() {
        val repo = Memoria().apply { errorCarga = true }
        val vm = crear(repo)
        assertFalse(vm.uiState.value.inventarioListo)
        assertEquals("Sin conexión", vm.uiState.value.persistencia)
        
        repo.errorCarga = false
        vm.recargarInventario()
        dispatcher.scheduler.runCurrent()

        assertTrue(vm.uiState.value.inventarioListo)
        assertEquals(demo.productos, vm.uiState.value.productos)
    }

    private fun recargaFallidaConservaLosDatosPrevios() {
        val repo = Memoria()
        val vm = crear(repo)
        repo.errorCarga = true
        vm.recargarInventario()
        dispatcher.scheduler.runCurrent()

        assertFalse(vm.uiState.value.guardando)
        assertEquals("No se pudo actualizar el inventario", vm.uiState.value.mensaje)
        assertEquals(demo.existencias, vm.uiState.value.existencias)
        assertTrue(vm.uiState.value.inventarioListo)
    }

    private fun guardadoRemotoFallidoRestauraYExigeRecarga() {
        val repo = Memoria().apply { errorGuardado = true }
        val vm = crear(repo)
        operador(vm)
        vm.onCantidadMovimiento("2")

        assertTrue(vm.registrarMovimiento())
        assertFalse(vm.registrarMovimiento())
        dispatcher.scheduler.runCurrent()

        assertFalse(vm.uiState.value.guardando)
        assertFalse(vm.uiState.value.inventarioListo)
        assertEquals(8, vm.uiState.value.stockDe(demo.productos.first()))
        assertTrue(vm.uiState.value.movimientos.isEmpty())
        assertEquals(0, repo.escrituras)

        repo.errorGuardado = false
        vm.recargarInventario()
        dispatcher.scheduler.runCurrent()
        assertTrue(vm.uiState.value.inventarioListo)
    }

    private fun ajusteExigeMotivoYCalculaPrevia() {
        val repo = Memoria()
        val vm = crear(repo)
        operador(vm)
        vm.onTipoMovimiento(TipoMovimiento.AJUSTE)
        assertNull(vm.resultadoMovimiento())

        vm.onCantidadMovimiento("-2")
        assertEquals(6, vm.resultadoMovimiento())
        assertFalse(vm.registrarMovimiento())
        assertEquals("El ajuste necesita un motivo", vm.uiState.value.mensaje)

        vm.onMotivoMovimiento("Corrección física")
        assertTrue(vm.registrarMovimiento())
        dispatcher.scheduler.runCurrent()

        assertEquals(
            6,
            repo.datos.existencias.first { it.tiendaId == "T-01" && it.codigoInterno == "P-001" }.cantidad
        )
        assertEquals("Corrección física", repo.datos.movimientos.single().motivo)
    }

    private fun conteoRechazaNegativosYPermiteLimpiarCantidad() {
        val vm = crear(Memoria())
        operador(vm)
        assertTrue(vm.iniciarConteo())

        vm.fijarCantidad("P-001", "-1")
        assertTrue(vm.uiState.value.conteo!!.contados.isEmpty())
        assertEquals(
            "El conteo debe ser un entero mayor o igual a 0",
            vm.uiState.value.mensaje
        )

        vm.fijarCantidad("P-001", "8")
        assertEquals(8, vm.uiState.value.conteo!!.contados["P-001"])
        vm.limpiarCantidadConteo("P-001")
        assertTrue(vm.uiState.value.conteo!!.contados.isEmpty())
    }

    private fun mensajesYEstadoTemporalSeLimpianAlCerrarSesion() {
        val vm = crear(Memoria())
        operador(vm)
        vm.codigoEscaneado("999")
        assertNotNull(vm.uiState.value.mensaje)
        vm.limpiarMensaje()
        assertNull(vm.uiState.value.mensaje)
        vm.onFiltroHistorial("Entrada")
        assertEquals("Entrada", vm.uiState.value.filtroHistorial)
        vm.cerrarSesion()
        assertEquals("", vm.uiState.value.filtroHistorial)
        assertEquals("", vm.uiState.value.nombreUsuario)
    }

    private fun reportesYConsultaClimaSeDeleganAlRepositorio() = runTest(dispatcher) {
        val reporte = ReporteRemoto(1L, "2026-12-05T00:00:00Z", 288, 3, 3)
        val reportes = ReportesRepository(object : ReportesApi {
            override suspend fun listar() = listOf(reporte)
            override suspend fun generar() = reporte
        })
        val clima = ClimaActual(
            ciudad = "Santiago",
            sistema = SistemaClima("CL"),
            condiciones = listOf(CondicionClima("clear sky", "cielo despejado")),
            atmosfera = AtmosferaClima(18.5, 17.2, 42),
            viento = VientoClima(3.1)
        )
        val externo = OpenWeatherRepository(object : OpenWeatherApi {
            override suspend fun climaActual(lat: Double, lon: Double, apiKey: String, units: String, lang: String) = clima
        }, "test-api-key")

        val vm = StockScanViewModel(Memoria(), externo, reportes)
        dispatcher.scheduler.runCurrent()

        vm.cargarClimaContexto()
        dispatcher.scheduler.runCurrent()
        assertEquals("Santiago", vm.climaContexto.value.clima?.ciudad)
        assertEquals(18.5, vm.climaContexto.value.clima?.atmosfera?.temperatura ?: 0.0, 0.01)
        assertFalse(vm.climaContexto.value.cargando)
        assertEquals(reporte, vm.generarReporte())
        assertEquals(listOf(reporte), vm.listarReportes())
        assertEquals(demo.productos, vm.uiState.value.productos)
    }

    private fun climaExternoSinClaveNoRealizaPeticion() = runTest(dispatcher) {
        val externo = OpenWeatherRepository(object : OpenWeatherApi {
            override suspend fun climaActual(lat: Double, lon: Double, apiKey: String, units: String, lang: String): ClimaActual =
                error("No se debe consultar sin API key")
        }, "")
        assertFalse(externo.configurado)
        assertTrue(runCatching { externo.obtenerSantiago() }.exceptionOrNull() is IllegalStateException)
    }

    private fun climaExternoConErrorPermiteReintentarSinCambiarInventario() {
        var consultas = 0
        val clima = ClimaActual(
            ciudad = "Santiago",
            sistema = SistemaClima("CL"),
            condiciones = listOf(CondicionClima("clear sky", "cielo despejado")),
            atmosfera = AtmosferaClima(18.5, 17.2, 42),
            viento = VientoClima(3.1)
        )
        val externo = OpenWeatherRepository(object : OpenWeatherApi {
            override suspend fun climaActual(lat: Double, lon: Double, apiKey: String, units: String, lang: String): ClimaActual {
                if (consultas++ == 0) throw IOException("Sin red")
                return clima
            }
        }, "test-api-key")
        val repo = Memoria()
        val vm = StockScanViewModel(repo, externo)
        dispatcher.scheduler.runCurrent()
        vm.cargarClimaContexto()
        dispatcher.scheduler.runCurrent()
        assertNotNull(vm.climaContexto.value.error)
        assertFalse(vm.climaContexto.value.cargando)
        assertNull(vm.climaContexto.value.clima)
        vm.cargarClimaContexto(recargar = true)
        dispatcher.scheduler.runCurrent()
        assertEquals(clima, vm.climaContexto.value.clima)
        assertNull(vm.climaContexto.value.error)
        vm.cargarClimaContexto()
        dispatcher.scheduler.runCurrent()
        assertEquals(2, consultas)
        assertEquals(0, repo.escrituras)
    }

    private fun reabreConteoYPermiteCorregirSinGuardar() {
        val repo = Memoria()
        val vm = crear(repo)
        operador(vm)
        assertFalse(vm.reabrirConteo())
        assertTrue(vm.iniciarConteo())
        assertFalse(vm.reabrirConteo())
        demo.productos.forEach { vm.fijarCantidad(it.codigoInterno, "1") }
        assertTrue(vm.revisarConteo())
        assertTrue(vm.reabrirConteo())
        assertFalse(vm.uiState.value.conteo!!.enRevision)
        vm.fijarCantidad("P-001", "2")
        assertEquals(2, vm.uiState.value.conteo!!.contados["P-001"])
        assertEquals(0, repo.escrituras)
    }

    private fun recargaRemotaYGuardadoSinCambios() = runTest(dispatcher) {
        val actualizado = demo.copy(
            existencias = demo.existencias.map {
                if (it.tiendaId == "T-01" && it.codigoInterno == "P-001") it.copy(cantidad = 11) else it
            }
        )
        var lecturas = 0
        val api = object : InventarioApi {
            override suspend fun obtener(): InventarioRemoto =
                if (lecturas++ == 0) InventarioRemoto(1, demo) else InventarioRemoto(2, actualizado)

            override suspend fun guardar(inventario: InventarioRemoto): InventarioRemoto =
                error("Sin cambios")
            override suspend fun productos(): List<Producto> = error("No se necesita")
            override suspend fun crear(cambio: CambioProducto): InventarioRemoto = error("No se necesita")
            override suspend fun editar(id: String, cambio: CambioProducto): InventarioRemoto =
                error("No se necesita")
            override suspend fun eliminar(id: String, version: Long): InventarioRemoto =
                error("No se necesita")
        }
        val local = Memoria()
        val repo = RemotoStockScanRepository(api, local)

        assertEquals(demo, repo.cargarInventario())
        assertEquals(actualizado, repo.recargarInventario())
        repo.guardarInventario(actualizado)
        assertEquals(2, lecturas)
        assertEquals(0, local.escrituras)
    }

    private fun modeloSinConteoYStockInexistente() {
        val estado = StockScanModel(tiendaId = "T-04")
        assertTrue(estado.diferenciasConteo().isEmpty())
        assertEquals(0, estado.stockDe(demo.productos.first()))
        assertNull(InventarioReglas.calcularNuevoStock(-1, TipoMovimiento.ENTRADA, 1))
    }

    // Casos agrupados por funcionalidad. Cada subescenario conserva sus aserciones.
    @Test
    fun cargaYRecargaRemotaRecuperanEstadoAnteFallos() {
        recuperaInventarioTrasFalloInicial()
        terminar()
        preparar()
        recargaFallidaConservaLosDatosPrevios()
        terminar()
        preparar()
        recargaRemotaYGuardadoSinCambios()
    }

    @Test
    fun persistenciaYValidacionDeAjustes() {
        ajusteExigeMotivoYCalculaPrevia()
        terminar()
        preparar()
        guardadoRemotoFallidoRestauraYExigeRecarga()
    }

    @Test
    fun conteoTemporalYFinDeSesion() {
        conteoRechazaNegativosYPermiteLimpiarCantidad()
        terminar()
        preparar()
        reabreConteoYPermiteCorregirSinGuardar()
        terminar()
        preparar()
        modeloSinConteoYStockInexistente()
        terminar()
        preparar()
        mensajesYEstadoTemporalSeLimpianAlCerrarSesion()
    }

    @Test
    fun integracionesDeReportesYClimaConReintento() {
        reportesYConsultaClimaSeDeleganAlRepositorio()
        terminar()
        preparar()
        climaExternoSinClaveNoRealizaPeticion()
        terminar()
        preparar()
        climaExternoConErrorPermiteReintentarSinCambiarInventario()
    }
}
