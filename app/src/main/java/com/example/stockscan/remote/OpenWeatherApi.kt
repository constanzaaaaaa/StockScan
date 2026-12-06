package com.example.stockscan.remote

import com.google.gson.annotations.SerializedName
import retrofit2.http.GET
import retrofit2.http.Query

/** Respuesta de Current Weather API de OpenWeather para Santiago de Chile. */
data class ClimaActual(
    @SerializedName("name") val ciudad: String?,
    @SerializedName("sys") val sistema: SistemaClima?,
    @SerializedName("weather") val condiciones: List<CondicionClima> = emptyList(),
    @SerializedName("main") val atmosfera: AtmosferaClima?,
    @SerializedName("wind") val viento: VientoClima?
)

data class SistemaClima(
    @SerializedName("country") val pais: String?
)

data class CondicionClima(
    @SerializedName("main") val categoria: String?,
    @SerializedName("description") val descripcion: String?
)

data class AtmosferaClima(
    @SerializedName("temp") val temperatura: Double?,
    @SerializedName("feels_like") val sensacion: Double?,
    @SerializedName("humidity") val humedad: Int?
)

data class VientoClima(
    @SerializedName("speed") val velocidad: Double?
)

interface OpenWeatherApi {
    @GET("data/2.5/weather")
    suspend fun climaActual(
        @Query("lat") lat: Double,
        @Query("lon") lon: Double,
        @Query("appid") apiKey: String,
        @Query("units") units: String = "metric",
        @Query("lang") lang: String = "es"
    ): ClimaActual
}
