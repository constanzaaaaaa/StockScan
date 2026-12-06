package com.example.stockscan.repository

import com.example.stockscan.remote.ClimaActual
import com.example.stockscan.remote.OpenWeatherApi

/** Consulta el clima actual de Santiago sin acoplar la pantalla al servicio HTTP. */
class OpenWeatherRepository(
    private val api: OpenWeatherApi,
    private val apiKey: String
) {
    val configurado: Boolean get() = apiKey.isNotBlank()

    suspend fun obtenerSantiago(): ClimaActual {
        check(configurado) { "Configura OPENWEATHER_API_KEY en local.properties" }
        return api.climaActual(
            lat = -33.4489,
            lon = -70.6693,
            apiKey = apiKey,
            units = "metric",
            lang = "es"
        )
    }
}
