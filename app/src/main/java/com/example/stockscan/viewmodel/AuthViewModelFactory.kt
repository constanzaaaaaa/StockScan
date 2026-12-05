package com.example.stockscan.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.stockscan.repository.CuentaRepository

class AuthViewModelFactory(private val cuentas: CuentaRepository) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(AuthViewModel::class.java)) return AuthViewModel(cuentas) as T
        throw IllegalArgumentException("ViewModel desconocido: ${modelClass.name}")
    }
}
