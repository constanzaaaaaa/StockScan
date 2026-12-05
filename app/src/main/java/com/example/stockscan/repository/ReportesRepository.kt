package com.example.stockscan.repository

import com.example.stockscan.remote.ReportesApi
class ReportesRepository(private val api: ReportesApi) {
    suspend fun generar() = api.generar()
    suspend fun listar() = api.listar()
}
