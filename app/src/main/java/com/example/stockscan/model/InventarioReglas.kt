package com.example.stockscan.model

// Reglas de dominio independientes de Android; StockScanViewModel las consulta antes de cambiar existencias.


object InventarioReglas {
    /** Calcula el stock resultante y rechaza cantidades inválidas. */
    fun calcularNuevoStock(actual: Int, tipo: TipoMovimiento, cantidad: Int): Int? {
        if (actual < 0) return null
        val nuevo: Long = when (tipo) {
            TipoMovimiento.ENTRADA -> if (cantidad > 0) actual.toLong() + cantidad else return null
            TipoMovimiento.SALIDA -> if (cantidad > 0) actual.toLong() - cantidad else return null
            TipoMovimiento.AJUSTE -> if (cantidad != 0) actual.toLong() + cantidad else return null
            TipoMovimiento.CONTEO -> if (cantidad >= 0) cantidad.toLong() else return null
        }
        return nuevo.takeIf { it in 0L..Int.MAX_VALUE.toLong() }?.toInt()
    }
    fun errorCantidadMovimiento(actual: Int, tipo: TipoMovimiento, cantidad: Int?): String? {
        if (cantidad == null) return "Ingresa una cantidad entera"
        if (calcularNuevoStock(actual, tipo, cantidad) != null) return null
        return if (tipo == TipoMovimiento.SALIDA && cantidad > actual) "Stock insuficiente"
        else "Cantidad inválida para ${tipo.titulo.lowercase()}"
    }

    fun errorMotivoMovimiento(tipo: TipoMovimiento, motivo: String): String? =
        if (tipo == TipoMovimiento.AJUSTE && motivo.isBlank()) "El ajuste necesita un motivo" else null

    fun errorCantidadConteo(valor: String): String? =
        if ((valor.toIntOrNull() ?: -1) < 0) "El conteo debe ser un entero mayor o igual a 0" else null

    fun errorCodigo(codigo: String, productos: List<Producto>): String? = when {
        codigo.isBlank() -> "Ingresa el código de barras"
        !codigo.all(Char::isDigit) -> "El código debe ser numérico"
        productos.none { it.codigoBarras == codigo } -> "Producto no encontrado; revisa el código"
        else -> null
    }

    fun errorMotivoReposicion(motivo: String): String? =
        if (motivo.isBlank()) "Escribe el motivo de reposición" else null

    /** Valida cantidad, motivo y disponibilidad antes de registrar una operación. */
    fun validarMovimiento(actual: Int, tipo: TipoMovimiento, cantidad: Int?, motivo: String): String? {
        if (cantidad == null) return "Ingresa una cantidad entera"
        return errorMotivoMovimiento(tipo, motivo) ?: errorCantidadMovimiento(actual, tipo, cantidad)
    }
}
