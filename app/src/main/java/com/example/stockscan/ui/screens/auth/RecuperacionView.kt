package com.example.stockscan.ui.screens.auth

import com.example.stockscan.ui.components.*
import com.example.stockscan.model.ValidacionCuenta
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.example.stockscan.navigation.Destinos
import com.example.stockscan.viewmodel.AuthViewModel

@Composable
fun RecuperacionView(navController: NavController, authViewModel: AuthViewModel) {
    val auth by authViewModel.uiState.collectAsStateWithLifecycle()
    var identificador by rememberSaveable { mutableStateOf("") }
    var codigo by rememberSaveable { mutableStateOf("") }
    var nuevaClave by remember { mutableStateOf("") }
    var confirmar by remember { mutableStateOf("") }
    var intentoSolicitud by rememberSaveable { mutableStateOf(false) }
    var intentoCambio by rememberSaveable { mutableStateOf(false) }
    val errorUsuario = ValidacionCuenta.identificador(identificador)
    val errorCodigo = ValidacionCuenta.codigo(codigo)
    val errorClave = ValidacionCuenta.nuevaClave(nuevaClave)
    val errorConfirmar = ValidacionCuenta.confirmacion(nuevaClave, confirmar)

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Seccion("Recuperar contraseña")
        Text("Solicita un código temporal con tu usuario o correo registrado.")
        OutlinedTextField(identificador, { identificador = it; authViewModel.limpiarMensajes() },
            label = { Text("Usuario o correo") }, leadingIcon = { Text("✉") },
            singleLine = true, modifier = Modifier.fillMaxWidth(),
            isError = (intentoSolicitud || intentoCambio) && errorUsuario != null,
            trailingIcon = { IconoValidacion(errorUsuario.takeIf { intentoSolicitud || intentoCambio }) },
            supportingText = { errorUsuario.takeIf { intentoSolicitud || intentoCambio }?.let { Text(it) } })
        Accion("Solicitar código", {
            intentoSolicitud = true
            if (errorUsuario == null) authViewModel.solicitarRecuperacion(identificador)
        }, habilitado = !auth.cargando)
        auth.codigoDemo?.let { demo ->
            Tarjeta("Código de recuperación de demostración", "$demo\nVence en 10 minutos. No hay proveedor de correo configurado; el código se muestra aquí explícitamente.")
        }
        OutlinedTextField(codigo, { codigo = it.filter(Char::isDigit) },
            label = { Text("Código de 6 dígitos") }, leadingIcon = { Text("🔢") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            isError = intentoCambio && errorCodigo != null,
            trailingIcon = { IconoValidacion(errorCodigo.takeIf { intentoCambio }) },
            supportingText = { errorCodigo.takeIf { intentoCambio }?.let { Text(it) } },
            singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(nuevaClave, { nuevaClave = it }, label = { Text("Nueva contraseña") },
            leadingIcon = { Text("🔒") }, visualTransformation = PasswordVisualTransformation(),
            isError = intentoCambio && errorClave != null,
            trailingIcon = { IconoValidacion(errorClave.takeIf { intentoCambio }) },
            supportingText = { errorClave.takeIf { intentoCambio }?.let { Text(it) } },
            singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(confirmar, { confirmar = it }, label = { Text("Confirmar nueva contraseña") },
            leadingIcon = { Text("🔐") }, visualTransformation = PasswordVisualTransformation(),
            isError = intentoCambio && errorConfirmar != null,
            trailingIcon = { IconoValidacion(errorConfirmar.takeIf { intentoCambio }) },
            supportingText = { errorConfirmar.takeIf { intentoCambio }?.let { Text(it) } },
            singleLine = true, modifier = Modifier.fillMaxWidth())
        auth.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        auth.mensaje?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
        Accion("Restablecer contraseña", {
            intentoCambio = true
            if (listOf(errorUsuario, errorCodigo, errorClave, errorConfirmar).all { it == null })
                authViewModel.restablecerClave(identificador, codigo, nuevaClave, confirmar)
        }, habilitado = !auth.cargando)
        if (auth.cargando) LinearProgressIndicator(Modifier.fillMaxWidth())
        TextButton(onClick = { navController.navigate(Destinos.Login.ruta) { popUpTo(Destinos.Login.ruta) { inclusive = true } } }) {
            Text("Volver al inicio de sesión")
        }
    }
}
