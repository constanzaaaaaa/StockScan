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
import java.io.IOException
import retrofit2.HttpException
import retrofit2.Response

@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelTest {
    private lateinit var dispatcher: kotlinx.coroutines.test.TestDispatcher
    private lateinit var repo: FakeCuentas
    private lateinit var vm: AuthViewModel

    private class FakeCuentas : CuentaRepository {
        var cuenta = AuthResponse("USR-1", "demo", "Usuario Demo", "demo@example.test", "OPERADOR", "token-1")
        var clave = "ClaveSegura-123"
        var codigo = "123456"
        var fallo: Exception? = null
        override suspend fun ingresar(identificador: String, clave: String): AuthResponse {
            fallo?.let { throw it }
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
        dispatcher = StandardTestDispatcher()
        Dispatchers.setMain(dispatcher)
        repo = FakeCuentas()
        vm = AuthViewModel(repo)
    }
    @After fun terminar() { Dispatchers.resetMain() }

    private fun loginCorrectoPublicaSesion() {
        var recibido: AuthResponse? = null
        vm.iniciarSesion("demo", "ClaveSegura-123") { recibido = it }
        dispatcher.scheduler.runCurrent()
        assertEquals("OPERADOR", recibido?.rol)
        assertEquals("USR-1", vm.uiState.value.sesion?.id)
        assertFalse(vm.uiState.value.cargando)
    }

    private fun loginVacioNoLlamaRepositorio() {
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

    private fun recuperacionYRestablecimientoUsanCodigo() {
        vm.solicitarRecuperacion("demo")
        dispatcher.scheduler.runCurrent()
        assertEquals("123456", vm.uiState.value.codigoDemo)
        vm.restablecerClave("demo", "123456", "ClaveNueva-123", "ClaveNueva-123")
        dispatcher.scheduler.runCurrent()
        assertEquals("Contraseña actualizada. Inicia sesión con tu nueva clave.", vm.uiState.value.mensaje)
    }

    private fun perfilValidaYActualizaDatos() {
        vm.actualizarPerfil("Nombre", "correo", "", "", "")
        assertNotNull(vm.uiState.value.error)
        vm.actualizarPerfil("Nombre Actualizado", "nuevo@example.test", "", "", "")
        dispatcher.scheduler.runCurrent()
        assertEquals("Nombre Actualizado", vm.uiState.value.sesion?.nombre)
    }
    private fun erroresDeRedYPermisosSeTraducenAMensajesClaros() {
        repo.fallo = IOException("offline")
        vm.iniciarSesion("demo", "ClaveSegura-123") {}
        dispatcher.scheduler.runCurrent()
        assertEquals("No hay conexión con el servicio de cuentas", vm.uiState.value.error)

        repo.fallo = HttpException(Response.error<AuthResponse>(403,
            okhttp3.ResponseBody.create(null, "forbidden")))
        vm.iniciarSesion("demo", "ClaveSegura-123") {}
        dispatcher.scheduler.runCurrent()
        assertEquals("Tu perfil no tiene permiso para esta acción", vm.uiState.value.error)
        assertFalse(vm.uiState.value.cargando)
    }

    private fun recuperacionYPerfilRechazanCamposIncompletos() {
        vm.solicitarRecuperacion(" ")
        assertEquals("Ingresa tu usuario o correo", vm.uiState.value.error)
        vm.restablecerClave("demo", "abc", "ClaveNueva-123", "ClaveNueva-123")
        assertEquals("El código debe tener 6 dígitos", vm.uiState.value.error)
        vm.restablecerClave("demo", "123456", "corta", "corta")
        assertEquals("La nueva contraseña debe tener al menos 8 caracteres", vm.uiState.value.error)
        vm.restablecerClave("demo", "123456", "ClaveNueva-123", "otra")
        assertEquals("Las contraseñas no coinciden", vm.uiState.value.error)
        vm.actualizarPerfil("Nombre", "correo@example.test", "", "ClaveNueva-123", "ClaveNueva-123")
        assertEquals("Ingresa tu contraseña actual", vm.uiState.value.error)
        vm.actualizarPerfil("Nombre", "correo@example.test", "actual", "ClaveNueva-123", "otra")
        assertEquals("Las contraseñas nuevas no coinciden", vm.uiState.value.error)
    }

    private fun cerrarSesionLimpiaEstadoInclusoSiFallaElRepositorio() {
        vm.iniciarSesion("demo", "ClaveSegura-123") {}
        dispatcher.scheduler.runCurrent()
        repo.fallo = IOException("offline")
        vm.cerrarSesion()
        dispatcher.scheduler.runCurrent()
        assertFalse(vm.uiState.value.cargando)
        assertNull(vm.uiState.value.sesion)
        assertNull(vm.uiState.value.error)
    }

    // Casos agrupados por funcionalidad. Cada subescenario conserva sus aserciones.
    @Test
    fun loginSesionYErroresDeComunicacion() {
        loginVacioNoLlamaRepositorio()
        terminar()
        preparar()
        loginCorrectoPublicaSesion()
        terminar()
        preparar()
        erroresDeRedYPermisosSeTraducenAMensajesClaros()
        terminar()
        preparar()
        cerrarSesionLimpiaEstadoInclusoSiFallaElRepositorio()
    }

    @Test
    fun recuperacionYPerfilValidanYActualizanLaCuenta() {
        recuperacionYPerfilRechazanCamposIncompletos()
        terminar()
        preparar()
        recuperacionYRestablecimientoUsanCodigo()
        terminar()
        preparar()
        perfilValidaYActualizaDatos()
    }
}
