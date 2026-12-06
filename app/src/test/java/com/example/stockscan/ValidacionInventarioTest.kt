package com.example.stockscan

import com.example.stockscan.model.*
import org.junit.Assert.*
import org.junit.Test

class ValidacionInventarioTest {
    private fun movimientoSeparaCantidadYMotivo() {
        assertEquals("Ingresa una cantidad entera", InventarioReglas.errorCantidadMovimiento(8, TipoMovimiento.ENTRADA, null))
        assertEquals("Stock insuficiente", InventarioReglas.errorCantidadMovimiento(8, TipoMovimiento.SALIDA, 9))
        assertNotNull(InventarioReglas.errorCantidadMovimiento(Int.MAX_VALUE, TipoMovimiento.ENTRADA, 1))
        assertNull(InventarioReglas.errorCantidadMovimiento(8, TipoMovimiento.SALIDA, 8))
        assertNotNull(InventarioReglas.errorMotivoMovimiento(TipoMovimiento.AJUSTE, " "))
        assertNull(InventarioReglas.errorMotivoMovimiento(TipoMovimiento.AJUSTE, "Conteo físico"))
        assertNull(InventarioReglas.errorMotivoMovimiento(TipoMovimiento.ENTRADA, ""))
    }
    private fun cantidadesConteoYCodigo() {
        assertNotNull(InventarioReglas.errorCantidadConteo(""))
        assertNotNull(InventarioReglas.errorCantidadConteo("-1"))
        assertNotNull(InventarioReglas.errorCantidadConteo("999999999999"))
        assertNull(InventarioReglas.errorCantidadConteo("0"))
        assertNotNull(InventarioReglas.errorCodigo("", DatosDemo.productos))
        assertNotNull(InventarioReglas.errorCodigo("abc", DatosDemo.productos))
        assertNotNull(InventarioReglas.errorCodigo("999", DatosDemo.productos))
        assertNull(InventarioReglas.errorCodigo(DatosDemo.productos.first().codigoBarras, DatosDemo.productos))
        assertNotNull(InventarioReglas.errorMotivoReposicion(" "))
        assertNull(InventarioReglas.errorMotivoReposicion("Reponer"))
    }
    private fun trasladoVacioYValido() {
        val vacio = ValidacionTraslado.validar(StockScanModel())
        assertNotNull(vacio.origen)
        assertNotNull(vacio.destino)
        assertNotNull(vacio.producto)
        assertNotNull(vacio.cantidad)
        val estado = StockScanModel(trasladoOrigenId = "T-01", trasladoDestinoId = "T-02",
            trasladoProductoId = "P-001", trasladoCantidad = "1")
        assertNull(ValidacionTraslado.validar(estado).primero())
        assertNotNull(ValidacionTraslado.validar(estado.copy(trasladoDestinoId = "T-01")).destino)
        assertNotNull(ValidacionTraslado.validar(estado.copy(trasladoDestinoId = "T-04")).destino)
        assertNotNull(ValidacionTraslado.validar(estado.copy(trasladoOrigenId = "desconocida")).origen)
        assertNotNull(ValidacionTraslado.validar(estado.copy(trasladoProductoId = "desconocido")).producto)
        assertNotNull(ValidacionTraslado.validar(estado.copy(trasladoCantidad = "0")).cantidad)
        assertNotNull(ValidacionTraslado.validar(estado.copy(trasladoCantidad = "999")).cantidad)
    }

    // Casos agrupados por funcionalidad. Cada subescenario conserva sus aserciones.
    @Test
    fun reglasDeInventarioValidanMovimientoConteoYTraslado() {
        movimientoSeparaCantidadYMotivo()
        cantidadesConteoYCodigo()
        trasladoVacioYValido()
    }
}
