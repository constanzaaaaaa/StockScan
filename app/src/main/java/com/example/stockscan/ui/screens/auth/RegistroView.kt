package com.example.stockscan.ui.screens.auth

import com.example.stockscan.ui.components.*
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
import com.example.stockscan.model.Perfil
import com.example.stockscan.navigation.Destinos
import com.example.stockscan.viewmodel.AuthViewModel
import com.example.stockscan.viewmodel.StockScanViewModel

@Composable
fun RegistroView(navController: NavController, viewModel: StockScanViewModel, authViewModel: AuthViewModel) {
    val auth by authViewModel.uiState.collectAsStateWithLifecycle()
    var nombre by rememberSaveable { mutableStateOf("") }
    var username by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var clave by rememberSaveable { mutableStateOf("") }
    var confirmar by rememberSaveable { mutableStateOf("") }
    var validar by rememberSaveable { mutableStateOf(false) }
    val errorNombre = if (validar && nombre.trim().length < 3) "Ingresa al menos 3 caracteres" else null
    val errorUsuario = if (validar && !username.matches(Regex("[A-Za-z0-9._-]{4,24}"))) "Usa 4 a 24 caracteres válidos" else null
    val errorEmail = if (validar && !email.matches(Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$"))) "Ingresa un correo válido" else null
    val errorClave = if (validar && clave.length < 8) "Usa al menos 8 caracteres" else null
    val errorConfirmar = if (validar && clave != confirmar) "Las contraseñas no coinciden" else null

    Pantalla(navController, viewModel, "Crear cuenta") {
        Seccion("Datos personales")
        OutlinedTextField(nombre, { nombre = it }, label = { Text("Nombre completo") },
            leadingIcon = { Text("👤") }, trailingIcon = { if (errorNombre != null) Text("⚠") else if (nombre.isNotBlank()) Text("✓") },
            isError = errorNombre != null, supportingText = { errorNombre?.let { Text(it) } },
            singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(username, { username = it }, label = { Text("Nombre de usuario") },
            leadingIcon = { Text("@") }, trailingIcon = { if (errorUsuario != null) Text("⚠") else if (username.isNotBlank()) Text("✓") },
            isError = errorUsuario != null, supportingText = { errorUsuario?.let { Text(it) } },
            singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(email, { email = it }, label = { Text("Correo electrónico") },
            leadingIcon = { Text("✉") }, trailingIcon = { if (errorEmail != null) Text("⚠") else if (email.isNotBlank()) Text("✓") },
            isError = errorEmail != null, supportingText = { errorEmail?.let { Text(it) } },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), singleLine = true,
            modifier = Modifier.fillMaxWidth())
        Seccion("Seguridad")
        OutlinedTextField(clave, { clave = it }, label = { Text("Contraseña") },
            leadingIcon = { Text("🔒") }, isError = errorClave != null,
            supportingText = { errorClave?.let { Text(it) } },
            visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(confirmar, { confirmar = it }, label = { Text("Confirmar contraseña") },
            leadingIcon = { Text("🔐") }, isError = errorConfirmar != null,
            supportingText = { errorConfirmar?.let { Text(it) } },
            visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
        Tarjeta("Perfil inicial", "Las cuentas nuevas comienzan como Operador. Los perfiles Bodega, Gerencia y Traslados no se pueden elegir durante el registro.")
        auth.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        auth.mensaje?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
        Accion("Crear cuenta", {
            validar = true
            if (errorNombre == null && errorUsuario == null && errorEmail == null &&
                errorClave == null && errorConfirmar == null) {
                authViewModel.registrar(nombre, username, email, clave) { cuenta ->
                    val rol = Perfil.entries.firstOrNull { it.name == cuenta.rol } ?: Perfil.OPERADOR
                    viewModel.establecerSesion(rol, cuenta.username, cuenta.nombre)
                    navController.navigate(Destinos.Tiendas.ruta) {
                        popUpTo(Destinos.Login.ruta) { inclusive = true }
                    }
                }
            }
        }, habilitado = !auth.cargando)
        if (auth.cargando) LinearProgressIndicator(Modifier.fillMaxWidth())
        TextButton(onClick = { navController.popBackStack() }) { Text("Volver al inicio de sesión") }
    }
}
