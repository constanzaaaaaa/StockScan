package com.example.stockscan

import com.example.stockscan.remote.OpenWeatherApi
import com.example.stockscan.repository.OpenWeatherRepository
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.*
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class OpenWeatherRepositoryTest {
    @Test
    fun consultaYDeserializaClimaActualDeSantiago() = runTest {
        val servidor = MockWebServer()
        servidor.enqueue(
            MockResponse()
                .setBody(
                    """{"name":"Santiago","sys":{"country":"CL"},"weather":[{"main":"Clear","description":"cielo despejado"}],"main":{"temp":18.5,"feels_like":17.2,"humidity":42},"wind":{"speed":3.1}}"""
                )
                .addHeader("Content-Type", "application/json")
        )
        servidor.start()
        try {
            val api = Retrofit.Builder()
                .baseUrl(servidor.url("/"))
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(OpenWeatherApi::class.java)
            val clima = OpenWeatherRepository(api, "test-api-key").obtenerSantiago()
            val solicitud = servidor.takeRequest()
            val url = solicitud.requestUrl!!

            assertEquals("Santiago", clima.ciudad)
            assertEquals("CL", clima.sistema?.pais)
            assertEquals("cielo despejado", clima.condiciones.firstOrNull()?.descripcion)
            assertEquals(18.5, clima.atmosfera?.temperatura ?: 0.0, 0.01)
            assertEquals(42, clima.atmosfera?.humedad)
            assertEquals(3.1, clima.viento?.velocidad ?: 0.0, 0.01)
            assertEquals("/data/2.5/weather", url.encodedPath)
            assertEquals("-33.4489", url.queryParameter("lat"))
            assertEquals("-70.6693", url.queryParameter("lon"))
            assertEquals("test-api-key", url.queryParameter("appid"))
            assertEquals("metric", url.queryParameter("units"))
            assertEquals("es", url.queryParameter("lang"))
        } finally {
            servidor.shutdown()
        }
    }

    @Test
    fun noConsultaSiFaltaLaClaveApi() = runTest {
        var consultado = false
        val api = object : OpenWeatherApi {
            override suspend fun climaActual(lat: Double, lon: Double, apiKey: String, units: String, lang: String): com.example.stockscan.remote.ClimaActual {
                consultado = true
                error("No debe invocar OpenWeather sin clave")
            }
        }
        val repo = OpenWeatherRepository(api, "")
        assertFalse(repo.configurado)
        assertTrue(runCatching { repo.obtenerSantiago() }.exceptionOrNull() is IllegalStateException)
        assertFalse(consultado)
    }
}
