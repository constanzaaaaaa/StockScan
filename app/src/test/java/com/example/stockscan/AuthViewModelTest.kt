package com.example.stockscan

import com.example.stockscan.remote.*
import com.example.stockscan.repository.CuentaRepository
import com.example.stockscan.viewmodel.AuthViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private lateinit var repo: FakeCuentas
    private lateinit var vm: AuthViewModel

    private class FakeCuentas : CuentaRepository {
        var cuenta = AuthResponse("USR-1", "demo", "Usuario Demo", "demo@example.test", "OPERADOR", "token-1")
        var clave = "ClaveSegura-123"
        var codigo = "123456"
        override suspend fun ingresar(identificador: String, clave: String): AuthResponse {
            if (identificador != cuenta.username || clave != this.clave) throw IllegalArgumentException("Credenciales incorrectas")
            return cuenta
        }
        override suspend fun registrar(nombre: String, username: String, email: String, clave: String): AuthResponse {
            this.clave = clave
            cuenta = AuthResponse("USR-2", username, nombre, email, "OPERADOR", "token-2")
            return cuenta
        }
        override suspend fun solicitarRecuperacion(identificador: String) =
            RecuperacionResponse("Código generado", codigo, 600)
        override suspend fun restablecerClave(identificador: String, codigo: String, nuevaClave: String) {
            if (codigo != this.codigo) throw IllegalArgumentException("Código inválido")
            clave = nuevaClave
        }
        override suspend fun actualizarPerfil(nombre: String, email: String, claveActual: String, nuevaClave: String): AuthResponse {
            if (claveActual.isNotBlank() && claveActual != clave) throw IllegalArgumentException("Clave incorrecta")
            if (nuevaClave.isNotBlank()) clave = nuevaClave
            cuenta = cuenta.copy(nombre = nombre, email = email)
            return cuenta
        }
        override suspend fun cerrarSesion() {}
    }

    @Before fun preparar() {
        Dispatchers.setMain(dispatcher)
        repo = FakeCuentas()
        vm = AuthViewModel(repo)
    }
    @After fun terminar() { Dispatchers.resetMain() }

    @Test fun loginCorrectoPublicaSesion() {
        var recibido: AuthResponse? = null
        vm.iniciarSesion("demo", "ClaveSegura-123") { recibido = it }
        dispatcher.scheduler.runCurrent()
        assertEquals("OPERADOR", recibido?.rol)
        assertEquals("USR-1", vm.uiState.value.sesion?.id)
        assertFalse(vm.uiState.value.cargando)
    }

    @Test fun loginVacioNoLlamaRepositorio() {
        vm.iniciarSesion("", "") {}
        assertEquals("Ingresa usuario/correo y contraseña", vm.uiState.value.error)
        assertNull(vm.uiState.value.sesion)
    }

    @Test fun registroValidaCamposYAsignaOperador() {
        vm.registrar("A", "bad", "correo", "123") {}
        assertNotNull(vm.uiState.value.error)
        vm.registrar("Nombre Nuevo", "nuevo-1", "nuevo@example.test", "ClaveSegura-123") {}
        dispatcher.scheduler.runCurrent()
        assertEquals("OPERADOR", vm.uiState.value.sesion?.rol)
        assertEquals("nuevo-1", vm.uiState.value.sesion?.username)
    }

    @Test fun recuperacionYRestablecimientoUsanCodigo() {
        vm.solicitarRecuperacion("demo")
        dispatcher.scheduler.runCurrent()
        assertEquals("123456", vm.uiState.value.codigoDemo)
        vm.restablecerClave("demo", "123456", "ClaveNueva-123", "ClaveNueva-123")
        dispatcher.scheduler.runCurrent()
        assertEquals("Contraseña actualizada. Inicia sesión con tu nueva clave.", vm.uiState.value.mensaje)
    }

    @Test fun perfilValidaYActualizaDatos() {
        vm.actualizarPerfil("Nombre", "correo", "", "", "")
        assertNotNull(vm.uiState.value.error)
        vm.actualizarPerfil("Nombre Actualizado", "nuevo@example.test", "", "", "")
        dispatcher.scheduler.runCurrent()
        assertEquals("Nombre Actualizado", vm.uiState.value.sesion?.nombre)
    }
}
