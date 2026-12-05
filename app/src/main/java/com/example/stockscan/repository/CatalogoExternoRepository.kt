package com.example.stockscan.repository

import com.example.stockscan.remote.CatalogoExternoApi
import com.example.stockscan.remote.ProductoExterno

class CatalogoExternoRepository(private val api: CatalogoExternoApi) {
    suspend fun buscar(codigo: String): ProductoExterno? {
        require(codigo.length in 8..14 && codigo.all { it in '0'..'9' })
        val resultado = api.buscar(codigo)
        return resultado.product.takeIf { resultado.status == 1 }
    }
}
