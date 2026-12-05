package com.example.stockscan.viewmodel

import androidx.lifecycle.ViewModel
import com.example.stockscan.model.ValidacionCuenta
import androidx.lifecycle.viewModelScope
import com.example.stockscan.remote.AuthResponse
import com.example.stockscan.repository.CuentaRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException

data class AuthUiState(
    val cargando: Boolean = false,
    val error: String? = null,
    val mensaje: String? = null,
    val codigoDemo: String? = null,
    val sesion: AuthResponse? = null
)

class AuthViewModel(private val cuentas: CuentaRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun iniciarSesion(identificador: String, clave: String, alCompletar: (AuthResponse) -> Unit) {
        if (ValidacionCuenta.identificador(identificador) != null || ValidacionCuenta.claveAcceso(clave) != null) {
            _uiState.update { it.copy(error = "Ingresa usuario/correo y contraseña", mensaje = null) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(cargando = true, error = null, mensaje = null) }
            try {
                val cuenta = cuentas.ingresar(identificador, clave)
                _uiState.update { it.copy(cargando = false, sesion = cuenta, error = null, mensaje = "Sesión iniciada") }
                alCompletar(cuenta)
            } catch (error: CancellationException) { throw error }
            catch (error: Exception) { _uiState.update { it.copy(cargando = false, error = mensajeError(error)) } }
        }
    }

    fun registrar(nombre: String, username: String, email: String, clave: String, alCompletar: (AuthResponse) -> Unit) {
        val error = ValidacionCuenta.nombre(nombre) ?: ValidacionCuenta.usuario(username)
            ?: ValidacionCuenta.correo(email) ?: ValidacionCuenta.clave(clave)
        if (error != null) { _uiState.update { it.copy(error = error, mensaje = null) }; return }
        viewModelScope.launch {
            _uiState.update { it.copy(cargando = true, error = null, mensaje = null) }
            try {
                val cuenta = cuentas.registrar(nombre, username, email, clave)
                _uiState.update { it.copy(cargando = false, sesion = cuenta, mensaje = "Cuenta creada. Tu perfil inicial es Operador.") }
                alCompletar(cuenta)
            } catch (error: CancellationException) { throw error }
            catch (error: Exception) { _uiState.update { it.copy(cargando = false, error = mensajeError(error)) } }
        }
    }

    fun solicitarRecuperacion(identificador: String) {
        if (ValidacionCuenta.identificador(identificador) != null) {
            _uiState.update { it.copy(error = "Ingresa tu usuario o correo", mensaje = null, codigoDemo = null) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(cargando = true, error = null, mensaje = null, codigoDemo = null) }
            try {
                val respuesta = cuentas.solicitarRecuperacion(identificador)
                _uiState.update { it.copy(cargando = false, mensaje = respuesta.mensaje, codigoDemo = respuesta.codigoDemo) }
            } catch (error: CancellationException) { throw error }
            catch (error: Exception) { _uiState.update { it.copy(cargando = false, error = mensajeError(error)) } }
        }
    }

    fun restablecerClave(identificador: String, codigo: String, nuevaClave: String, confirmarClave: String) {
        val error = ValidacionCuenta.identificador(identificador) ?: ValidacionCuenta.codigo(codigo)
            ?: ValidacionCuenta.nuevaClave(nuevaClave) ?: ValidacionCuenta.confirmacion(nuevaClave, confirmarClave)
        if (error != null) { _uiState.update { it.copy(error = error, mensaje = null) }; return }
        viewModelScope.launch {
            _uiState.update { it.copy(cargando = true, error = null, mensaje = null) }
            try {
                cuentas.restablecerClave(identificador, codigo, nuevaClave)
                _uiState.update { it.copy(cargando = false, mensaje = "Contraseña actualizada. Inicia sesión con tu nueva clave.", codigoDemo = null) }
            } catch (error: CancellationException) { throw error }
            catch (error: Exception) { _uiState.update { it.copy(cargando = false, error = mensajeError(error)) } }
        }
    }

    fun actualizarPerfil(nombre: String, email: String, claveActual: String, nuevaClave: String, confirmarClave: String) {
        val cambiar = ValidacionCuenta.cambioSolicitado(claveActual, nuevaClave, confirmarClave)
        val error = ValidacionCuenta.nombre(nombre) ?: ValidacionCuenta.correo(email)
            ?: if (cambiar) {
                ValidacionCuenta.claveActual(claveActual) ?: ValidacionCuenta.nuevaClave(nuevaClave)
                    ?: ValidacionCuenta.confirmacion(nuevaClave, confirmarClave)?.let { "Las contraseñas nuevas no coinciden" }
            } else null
        if (error != null) { _uiState.update { it.copy(error = error, mensaje = null) }; return }
        viewModelScope.launch {
            _uiState.update { it.copy(cargando = true, error = null, mensaje = null) }
            try {
                val cuenta = cuentas.actualizarPerfil(nombre, email, claveActual, nuevaClave)
                _uiState.update { it.copy(cargando = false, sesion = cuenta, mensaje = "Perfil actualizado") }
            } catch (error: CancellationException) { throw error }
            catch (error: Exception) { _uiState.update { it.copy(cargando = false, error = mensajeError(error)) } }
        }
    }

    fun cerrarSesion() {
        viewModelScope.launch {
            try { cuentas.cerrarSesion() }
            catch (_: Exception) { /* El token local también se limpia en el Repository. */ }
            _uiState.update { AuthUiState() }
        }
    }

    fun limpiarMensajes() { _uiState.update { it.copy(error = null, mensaje = null) } }

    private fun mensajeError(error: Exception): String = when (error) {
        is HttpException -> when (error.code()) {
            400 -> "Revisa los datos ingresados"
            401 -> "Usuario, contraseña o código incorrectos"
            403 -> "Tu perfil no tiene permiso para esta acción"
            409 -> "El usuario o correo ya está registrado"
            else -> "El servidor respondió con error (${error.code()})"
        }
        is IOException -> "No hay conexión con el servicio de cuentas"
        else -> "No se pudo completar la operación. Intenta nuevamente."
    }
}
