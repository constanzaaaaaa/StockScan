package com.example.stockscan

import com.example.stockscan.model.ValidacionCuenta
import org.junit.Assert.*
import org.junit.Test

class ValidacionCuentaTest {
    private fun camposObligatoriosYFormato() {
        assertNotNull(ValidacionCuenta.identificador(" "))
        assertNull(ValidacionCuenta.identificador("OP-007"))
        assertNotNull(ValidacionCuenta.claveAcceso(""))
        assertNull(ValidacionCuenta.claveAcceso("a"))
        assertNotNull(ValidacionCuenta.nombre(" A "))
        assertNull(ValidacionCuenta.nombre("Ana"))
        assertNotNull(ValidacionCuenta.usuario("a b"))
        assertNull(ValidacionCuenta.usuario("user-1"))
        assertNotNull(ValidacionCuenta.correo("a@b"))
        assertNull(ValidacionCuenta.correo("a@b.cl"))
        assertNotNull(ValidacionCuenta.clave("1234567"))
        assertNull(ValidacionCuenta.clave("12345678"))
    }
    private fun recuperacionYConfirmacion() {
        assertNotNull(ValidacionCuenta.codigo("12345"))
        assertNotNull(ValidacionCuenta.codigo("12a456"))
        assertNull(ValidacionCuenta.codigo("123456"))
        assertNotNull(ValidacionCuenta.nuevaClave("corta"))
        assertNull(ValidacionCuenta.nuevaClave("Clave-123"))
        assertNotNull(ValidacionCuenta.confirmacion("", ""))
        assertNotNull(ValidacionCuenta.confirmacion("Clave-123", "Otra"))
        assertNull(ValidacionCuenta.confirmacion("Clave-123", "Clave-123"))
    }
    private fun cambioOpcionalDeClave() {
        assertFalse(ValidacionCuenta.cambioSolicitado("", "", ""))
        assertTrue(ValidacionCuenta.cambioSolicitado("actual", "", ""))
        assertTrue(ValidacionCuenta.cambioSolicitado("", "nueva", ""))
        assertTrue(ValidacionCuenta.cambioSolicitado("", "", "confirmar"))
        assertNotNull(ValidacionCuenta.claveActual(""))
        assertNull(ValidacionCuenta.claveActual("actual"))
    }

    // Casos agrupados por funcionalidad. Cada subescenario conserva sus aserciones.
    @Test
    fun reglasDeCuentaValidanCamposRecuperacionYCambioDeClave() {
        camposObligatoriosYFormato()
        recuperacionYConfirmacion()
        cambioOpcionalDeClave()
    }
}
