package com.example.stockscan.remote

import com.google.gson.annotations.SerializedName
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

/** Datos públicos de un país devueltos por REST Countries v3.1. */
data class PaisExterno(
    @SerializedName("name") val nombre: NombrePais?,
    @SerializedName("capital") val capitales: List<String>?,
    @SerializedName("region") val region: String?,
    @SerializedName("subregion") val subregion: String?,
    @SerializedName("population") val poblacion: Long?,
    @SerializedName("cca2") val codigoIso: String?
)

data class NombrePais(
    @SerializedName("common") val comun: String?,
    @SerializedName("official") val oficial: String?
)

interface RestCountriesApi {
    @GET("v3.1/name/{nombre}")
    suspend fun buscar(
        @Path("nombre") nombre: String,
        @Query("fullText") fullText: Boolean = true,
        @Query("fields") campos: String = "name,capital,region,subregion,population,cca2"
    ): List<PaisExterno>
}
