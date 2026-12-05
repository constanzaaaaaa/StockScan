package com.example.stockscan.model

data class ErroresTraslado(
    val origen: String? = null,
    val destino: String? = null,
    val producto: String? = null,
    val cantidad: String? = null
) {
    fun primero(): String? = origen ?: destino ?: producto ?: cantidad
}

object ValidacionTraslado {
    fun validar(e: StockScanModel): ErroresTraslado {
        val origen = e.tiendas.firstOrNull { it.id == e.trasladoOrigenId }
        val destino = e.tiendas.firstOrNull { it.id == e.trasladoDestinoId }
        val producto = e.productos.firstOrNull { it.codigoInterno == e.trasladoProductoId }
        val cantidad = e.trasladoCantidad.toIntOrNull()
        val errorOrigen = when {
            e.trasladoOrigenId == null -> "Selecciona la tienda de origen"
            origen == null -> "La tienda de origen no existe"
            !origen.habilitada -> "La tienda de origen está deshabilitada"
            else -> null
        }
        val errorDestino = when {
            e.trasladoDestinoId == null -> "Selecciona la tienda de destino"
            e.trasladoDestinoId == e.trasladoOrigenId -> "El origen y el destino deben ser diferentes"
            destino == null -> "La tienda de destino no existe"
            !destino.habilitada -> "La tienda de destino está deshabilitada"
            else -> null
        }
        val errorProducto = when {
            e.trasladoProductoId == null -> "Selecciona un producto"
            producto == null -> "El producto seleccionado no existe"
            else -> null
        }
        val errorCantidad = when {
            cantidad == null -> "Ingresa una cantidad entera"
            cantidad <= 0 -> "La cantidad debe ser mayor que cero"
            origen != null && producto != null && cantidad > e.stockDe(producto, origen.id) ->
                "Stock insuficiente en ${origen.nombre}: hay ${e.stockDe(producto, origen.id)} unidades"
            destino != null && producto != null &&
                e.stockDe(producto, destino.id).toLong() + cantidad.toLong() > Int.MAX_VALUE.toLong() ->
                "La cantidad supera el límite de existencias"
            else -> null
        }
        return ErroresTraslado(errorOrigen, errorDestino, errorProducto, errorCantidad)
    }
}
