package com.example.stockscan.repository

import com.example.stockscan.remote.CambioProducto
import com.example.stockscan.remote.InventarioApi
import com.example.stockscan.remote.InventarioRemoto
import java.io.IOException

/** Mantiene Room como modo local independiente. No sube datos locales al servidor automáticamente. */
class RemotoStockScanRepository(
    private val api: InventarioApi,
    private val local: StockScanRepository
) : StockScanRepository {
    private var remoto: InventarioRemoto? = null
    private var modoLocal = false
    override val modo: String get() = if (modoLocal) "LOCAL · sin sincronización" else "REMOTO · Spring Boot"

    override suspend fun cargarInventario(): InventarioPersistido {
        return try {
            val recibido = api.obtener()
            remoto = recibido
            modoLocal = false
            recibido.datos
        } catch (e: IOException) {
            modoLocal = true
            local.cargarInventario()
        }
    }

    override suspend fun recargarInventario(): InventarioPersistido {
        if (modoLocal) return local.cargarInventario()
        val recibido = api.obtener()
        remoto = recibido
        return recibido.datos
    }

    override suspend fun guardarInventario(datos: InventarioPersistido) {
        if (modoLocal) {
            local.guardarInventario(datos)
            return
        }
        val anterior = checkNotNull(remoto)
        val antes = anterior.datos
        val agregados = datos.productos.filter { p -> antes.productos.none { it.codigoInterno == p.codigoInterno } }
        val editados = datos.productos.filter { p -> antes.productos.any { it.codigoInterno == p.codigoInterno && it != p } }
        val eliminados = antes.productos.filter { p -> datos.productos.none { it.codigoInterno == p.codigoInterno } }
        val soloCatalogo = antes.copy(productos = datos.productos, existencias = datos.existencias) == datos
        if (antes == datos) return
        remoto = when {
            soloCatalogo && agregados.size == 1 && editados.isEmpty() && eliminados.isEmpty() && antes.existencias == datos.existencias ->
                api.crear(CambioProducto(anterior.version, agregados.single()))
            soloCatalogo && editados.size == 1 && agregados.isEmpty() && eliminados.isEmpty() && antes.existencias == datos.existencias ->
                api.editar(editados.single().codigoInterno, CambioProducto(anterior.version, editados.single()))
            soloCatalogo && eliminados.size == 1 && agregados.isEmpty() && editados.isEmpty() ->
                api.eliminar(eliminados.single().codigoInterno, anterior.version)
            else -> api.guardar(InventarioRemoto(anterior.version, datos))
        }
    }
}
