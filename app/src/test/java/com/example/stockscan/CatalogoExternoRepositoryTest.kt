package com.example.stockscan
import com.example.stockscan.remote.*
import com.example.stockscan.repository.CatalogoExternoRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

class CatalogoExternoRepositoryTest {
    @Test fun devuelveSoloProductoEncontrado() = runTest {
        val api = object : CatalogoExternoApi {
            override suspend fun buscar(codigo: String, campos: String) =
                if (codigo == "3017620422003") RespuestaExterna(1, ProductoExterno("Crema", "Marca", "Alimentos"))
                else RespuestaExterna(0, null)
        }
        val repo = CatalogoExternoRepository(api)
        assertEquals("Crema", repo.buscar("3017620422003")?.nombre)
        assertNull(repo.buscar("12345678"))
    }
}
