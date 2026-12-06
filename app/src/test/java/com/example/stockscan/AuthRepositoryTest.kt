package com.example.stockscan

import com.example.stockscan.remote.*
import com.example.stockscan.repository.AuthRepository
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class AuthRepositoryTest {
    private class Api : AuthApi {
        var respuesta = AuthResponse("USR-1", "demo", "Demo", "demo@example.test", "OPERADOR", "token")
        var recovery = RecuperacionResponse("Código de demo", "123456", 600)
        var errorLogout = false
        var ultimoRegistro: RegistroRequest? = null
        var ultimoLogin: LoginRequest? = null
        var ultimoPerfil: PerfilRequest? = null
        var ultimoReset: RestablecerRequest? = null
        var ultimoRecovery: RecuperacionRequest? = null
        var logoutLlamado = false

        override suspend fun registrar(solicitud: RegistroRequest): AuthResponse {
            ultimoRegistro = solicitud
            return respuesta
        }
        override suspend fun ingresar(solicitud: LoginRequest): AuthResponse {
            ultimoLogin = solicitud
            return respuesta
        }
        override suspend fun solicitarRecuperacion(solicitud: RecuperacionRequest): RecuperacionResponse {
            ultimoRecovery = solicitud
            return recovery
        }
        override suspend fun restablecerClave(solicitud: RestablecerRequest) { ultimoReset = solicitud }
        override suspend fun perfil(): AuthResponse = respuesta
        override suspend fun actualizarPerfil(solicitud: PerfilRequest): AuthResponse {
            ultimoPerfil = solicitud
            return respuesta
        }
        override suspend fun cerrarSesion() {
            logoutLlamado = true
            if (errorLogout) error("Sin conexión")
        }
    }

    private lateinit var api: Api
    private lateinit var repo: AuthRepository

    @Before fun preparar() {
        api = Api()
        repo = AuthRepository(api)
        SesionActiva.limpiar()
    }

    @After fun limpiar() { SesionActiva.limpiar() }

    private fun loginYRegistroGuardanElTokenYNormalizanDatos() {
        val login = kotlinx.coroutines.runBlocking { repo.ingresar(" demo ", "Clave-123") }
        assertEquals("token", SesionActiva.token)
        assertEquals("demo", api.ultimoLogin?.identificador)
        assertEquals(login, api.respuesta)

        SesionActiva.limpiar()
        kotlinx.coroutines.runBlocking { repo.registrar(" Nombre ", " usuario ", " correo@example.test ", "Clave-123") }
        assertEquals("token", SesionActiva.token)
        assertEquals("Nombre", api.ultimoRegistro?.nombre)
        assertEquals("usuario", api.ultimoRegistro?.username)
        assertEquals("correo@example.test", api.ultimoRegistro?.email)
    }

    @Test fun recuperacionYRestablecimientoDeleganLosDatosSinGuardarElCodigo() {
        val respuesta = kotlinx.coroutines.runBlocking { repo.solicitarRecuperacion(" demo ") }
        assertEquals("123456", respuesta.codigoDemo)
        assertEquals("demo", api.ultimoRecovery?.identificador)
        kotlinx.coroutines.runBlocking { repo.restablecerClave(" demo ", " 123456 ", "Nueva-123") }
        assertEquals("123456", api.ultimoReset?.codigo)
        assertNull(SesionActiva.token)
    }

    private fun actualizarPerfilConservaTokenSiLaRespuestaNoIncluyeUno() {
        SesionActiva.establecer("token-anterior")
        api.respuesta = api.respuesta.copy(token = null)
        kotlinx.coroutines.runBlocking {
            repo.actualizarPerfil(" Nombre ", " correo@example.test ", "", "")
        }
        assertEquals("token-anterior", SesionActiva.token)
        assertEquals("Nombre", api.ultimoPerfil?.nombre)
    }

    private fun actualizarPerfilReemplazaTokenSiServidorLoRota() {
        SesionActiva.establecer("token-anterior")
        api.respuesta = api.respuesta.copy(token = "token-nuevo")
        kotlinx.coroutines.runBlocking { repo.actualizarPerfil("Nombre", "correo@example.test", "", "") }
        assertEquals("token-nuevo", SesionActiva.token)
    }

    private fun cerrarSesionLimpiaTokenInclusoSiElServidorFalla() {
        SesionActiva.establecer("token")
        api.errorLogout = true
        assertThrows(IllegalStateException::class.java) {
            kotlinx.coroutines.runBlocking { repo.cerrarSesion() }
        }
        assertTrue(api.logoutLlamado)
        assertNull(SesionActiva.token)
    }

    private fun cerrarSesionSinTokenNoLlamaAlServidor() {
        kotlinx.coroutines.runBlocking { repo.cerrarSesion() }
        assertFalse(api.logoutLlamado)
    }

    // Casos agrupados por funcionalidad. Cada subescenario conserva sus aserciones.
    @Test
    fun sesionNormalizaCredencialesGestionaTokensYCierraSesion() {
        loginYRegistroGuardanElTokenYNormalizanDatos()
        limpiar()
        preparar()
        actualizarPerfilConservaTokenSiLaRespuestaNoIncluyeUno()
        limpiar()
        preparar()
        actualizarPerfilReemplazaTokenSiServidorLoRota()
        limpiar()
        preparar()
        cerrarSesionLimpiaTokenInclusoSiElServidorFalla()
        limpiar()
        preparar()
        cerrarSesionSinTokenNoLlamaAlServidor()
    }
}
