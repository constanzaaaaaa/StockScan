package com.example.stockscan

import com.example.stockscan.model.*
import com.example.stockscan.repository.*
import com.example.stockscan.remote.*
import com.google.gson.Gson
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.*
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class RemotoStockScanRepositoryTest {
    private val demo = InventarioPersistido(DatosDemo.tiendas, DatosDemo.productos, DatosDemo.existencias, emptyList(), emptyList())
    private class Local(val datos: InventarioPersistido) : StockScanRepository {
        var escrituras = 0
        override suspend fun cargarInventario() = datos
        override suspend fun guardarInventario(datos: InventarioPersistido) { escrituras++ }
    }
    private fun respuesta(version: Long, datos: InventarioPersistido) = MockResponse()
        .setHeader("Content-Type", "application/json").setBody(Gson().toJson(InventarioRemoto(version, datos)))
    @Test fun usaEndpointsCrudYStock() = runTest {
        MockWebServer().use { server ->
            server.enqueue(respuesta(0, demo))
            val nuevo = Producto("P-004", "1234", "Nuevo", "Test", "", 0)
            val creado = demo.copy(productos = demo.productos + nuevo)
            val editado = creado.copy(productos = demo.productos + nuevo.copy(nombre = "Editado"))
            val movido = demo.copy(existencias = demo.existencias.map { if(it == demo.existencias.first()) it.copy(cantidad = 10) else it })
            server.enqueue(respuesta(1, creado))
            server.enqueue(respuesta(2, editado))
            server.enqueue(respuesta(3, demo))
            server.enqueue(respuesta(4, movido))
            val api = Retrofit.Builder().baseUrl(server.url("/")).addConverterFactory(GsonConverterFactory.create())
                .build().create(InventarioApi::class.java)
            val local = Local(demo)
            val repo = RemotoStockScanRepository(api, local)
            assertEquals(demo, repo.cargarInventario())
            repo.guardarInventario(creado)
            repo.guardarInventario(editado)
            repo.guardarInventario(demo)
            repo.guardarInventario(movido)
            assertEquals("GET", server.takeRequest().method)
            assertEquals("POST", server.takeRequest().method)
            assertEquals("PUT", server.takeRequest().method)
            val borrar = server.takeRequest()
            assertEquals("DELETE", borrar.method)
            assertTrue(borrar.path!!.contains("version=2"))
            assertEquals("/api/inventario", server.takeRequest().path)
            assertEquals(0, local.escrituras)
        }
    }
    @Test fun modoLocalNoSubeDatos() = runTest {
        val api = object : InventarioApi {
            override suspend fun obtener(): InventarioRemoto = throw java.io.IOException("sin conexión")
            override suspend fun guardar(inventario: InventarioRemoto): InventarioRemoto = error("No debe llamar")
            override suspend fun productos(): List<Producto> = error("No debe llamar")
            override suspend fun crear(cambio: CambioProducto): InventarioRemoto = error("No debe llamar")
            override suspend fun editar(id: String, cambio: CambioProducto): InventarioRemoto = error("No debe llamar")
            override suspend fun eliminar(id: String, version: Long): InventarioRemoto = error("No debe llamar")
        }
        val local = Local(demo)
        val repo = RemotoStockScanRepository(api, local)
        assertEquals(demo, repo.cargarInventario())
        assertTrue(repo.modo.startsWith("LOCAL"))
        repo.guardarInventario(demo)
        assertEquals(1, local.escrituras)
    }
}
