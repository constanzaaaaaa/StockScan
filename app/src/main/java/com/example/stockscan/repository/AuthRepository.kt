package com.example.stockscan.repository

import com.example.stockscan.remote.*

interface CuentaRepository {
    suspend fun ingresar(identificador: String, clave: String): AuthResponse
    suspend fun registrar(nombre: String, username: String, email: String, clave: String): AuthResponse
    suspend fun solicitarRecuperacion(identificador: String): RecuperacionResponse
    suspend fun restablecerClave(identificador: String, codigo: String, nuevaClave: String)
    suspend fun actualizarPerfil(nombre: String, email: String, claveActual: String, nuevaClave: String): AuthResponse
    suspend fun cerrarSesion()
}

class AuthRepository(private val api: AuthApi) : CuentaRepository {
    override suspend fun ingresar(identificador: String, clave: String): AuthResponse =
        api.ingresar(LoginRequest(identificador.trim(), clave)).also { SesionActiva.establecer(it.token) }

    override suspend fun registrar(nombre: String, username: String, email: String, clave: String): AuthResponse =
        api.registrar(RegistroRequest(nombre.trim(), username.trim(), email.trim(), clave))
            .also { SesionActiva.establecer(it.token) }

    override suspend fun solicitarRecuperacion(identificador: String): RecuperacionResponse =
        api.solicitarRecuperacion(RecuperacionRequest(identificador.trim()))

    override suspend fun restablecerClave(identificador: String, codigo: String, nuevaClave: String) {
        api.restablecerClave(RestablecerRequest(identificador.trim(), codigo.trim(), nuevaClave))
    }

    override suspend fun actualizarPerfil(nombre: String, email: String, claveActual: String, nuevaClave: String): AuthResponse =
        api.actualizarPerfil(PerfilRequest(nombre.trim(), email.trim(), claveActual, nuevaClave))
            .also { respuesta -> respuesta.token?.let(SesionActiva::establecer) }

    override suspend fun cerrarSesion() {
        try { if (SesionActiva.token != null) api.cerrarSesion() }
        finally { SesionActiva.limpiar() }
    }
}
