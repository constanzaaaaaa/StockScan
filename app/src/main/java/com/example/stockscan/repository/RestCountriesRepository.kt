package com.example.stockscan.repository

import com.example.stockscan.remote.PaisExterno
import com.example.stockscan.remote.RestCountriesApi

/** Encapsula las consultas de contexto geográfico a la API pública REST Countries. */
class RestCountriesRepository(private val api: RestCountriesApi) {
    suspend fun buscarPorNombre(nombre: String): PaisExterno? {
        val consulta = nombre.trim()
        require(consulta.isNotEmpty()) { "Ingresa el nombre de un país" }
        return api.buscar(consulta).firstOrNull()
    }

    suspend fun obtenerChile(): PaisExterno? = buscarPorNombre("Chile")
}
