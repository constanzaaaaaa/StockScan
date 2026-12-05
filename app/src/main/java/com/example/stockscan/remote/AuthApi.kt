package com.example.stockscan.remote

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT

data class RegistroRequest(val nombre: String, val username: String, val email: String, val password: String)
data class LoginRequest(val identificador: String, val password: String)
data class PerfilRequest(val nombre: String, val email: String, val claveActual: String, val nuevaClave: String)
data class RecuperacionRequest(val identificador: String)
data class RecuperacionResponse(val mensaje: String, val codigoDemo: String?, val venceEnSegundos: Long)
data class RestablecerRequest(val identificador: String, val codigo: String, val nuevaClave: String)
data class AuthResponse(val id: String, val username: String, val nombre: String, val email: String, val rol: String, val token: String? = null)

interface AuthApi {
    @POST("api/auth/register") suspend fun registrar(@Body solicitud: RegistroRequest): AuthResponse
    @POST("api/auth/login") suspend fun ingresar(@Body solicitud: LoginRequest): AuthResponse
    @POST("api/auth/recovery/request") suspend fun solicitarRecuperacion(@Body solicitud: RecuperacionRequest): RecuperacionResponse
    @POST("api/auth/recovery/reset") suspend fun restablecerClave(@Body solicitud: RestablecerRequest)
    @GET("api/auth/profile") suspend fun perfil(): AuthResponse
    @PUT("api/auth/profile") suspend fun actualizarPerfil(@Body solicitud: PerfilRequest): AuthResponse
    @POST("api/auth/logout") suspend fun cerrarSesion()
}

object SesionActiva {
    @Volatile var token: String? = null
        private set
    fun establecer(nuevo: String?) { token = nuevo }
    fun limpiar() { token = null }
}
