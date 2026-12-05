package com.example.stockscan

import com.example.stockscan.remote.RestCountriesApi
import com.example.stockscan.repository.RestCountriesRepository
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class RestCountriesRepositoryTest {
    @Test
    fun consultaYDeserializaDatosDeChile() = runTest {
        val servidor = MockWebServer()
        servidor.enqueue(
            MockResponse()
                .setBody(
                    """[{"name":{"common":"Chile","official":"Republic of Chile"},"capital":["Santiago"],"region":"Americas","subregion":"South America","population":19629590,"cca2":"CL"}]"""
                )
                .addHeader("Content-Type", "application/json")
        )
        servidor.start()
        try {
            val api = Retrofit.Builder()
                .baseUrl(servidor.url("/"))
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(RestCountriesApi::class.java)
            val pais = RestCountriesRepository(api).obtenerChile()
            val solicitud = servidor.takeRequest()

            assertEquals("Chile", pais?.nombre?.comun)
            assertEquals("Santiago", pais?.capitales?.firstOrNull())
            assertEquals("Americas", pais?.region)
            assertEquals(19629590L, pais?.poblacion)
            assertTrue(solicitud.path.orEmpty().startsWith("/v3.1/name/Chile?"))
            assertTrue(solicitud.path.orEmpty().contains("fullText=true"))
            assertTrue(solicitud.path.orEmpty().contains("fields="))
        } finally {
            servidor.shutdown()
        }
    }

    @Test(expected = IllegalArgumentException::class)
    fun rechazaNombreDePaisVacio() = runTest {
        val api = object : RestCountriesApi {
            override suspend fun buscar(nombre: String, fullText: Boolean, campos: String) = emptyList<com.example.stockscan.remote.PaisExterno>()
        }
        RestCountriesRepository(api).buscarPorNombre("   ")
    }
}
