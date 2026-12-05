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
    var clave by remember { mutableStateOf("") }
    var confirmar by remember { mutableStateOf("") }
    var validar by rememberSaveable { mutableStateOf(false) }
    val errorNombre = ValidacionCuenta.nombre(nombre)
    val errorUsuario = ValidacionCuenta.usuario(username)
    val errorEmail = ValidacionCuenta.correo(email)
    val errorClave = ValidacionCuenta.clave(clave)
    val errorConfirmar = ValidacionCuenta.confirmacion(clave, confirmar)


    Pantalla(navController, viewModel, "Crear cuenta", mostrarNavegacion = false) {
        Seccion("Datos personales")
        OutlinedTextField(nombre, { nombre = it }, label = { Text("Nombre completo") },
            leadingIcon = { Text("👤") }, trailingIcon = { IconoValidacion(errorNombre.takeIf { validar }, errorNombre == null) },
            isError = validar && errorNombre != null, supportingText = { errorNombre.takeIf { validar }?.let { Text(it) } },
            singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(username, { username = it }, label = { Text("Nombre de usuario") },
            leadingIcon = { Text("@") }, trailingIcon = { IconoValidacion(errorUsuario.takeIf { validar }, errorUsuario == null) },
            isError = validar && errorUsuario != null, supportingText = { errorUsuario.takeIf { validar }?.let { Text(it) } },
            singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(email, { email = it }, label = { Text("Correo electrónico") },
            leadingIcon = { Text("✉") }, trailingIcon = { IconoValidacion(errorEmail.takeIf { validar }, errorEmail == null) },
            isError = validar && errorEmail != null, supportingText = { errorEmail.takeIf { validar }?.let { Text(it) } },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), singleLine = true,
            modifier = Modifier.fillMaxWidth())
        Seccion("Seguridad")
        OutlinedTextField(clave, { clave = it }, label = { Text("Contraseña") },
            leadingIcon = { Text("🔒") }, trailingIcon = { IconoValidacion(errorClave.takeIf { validar }) }, isError = validar && errorClave != null,
            supportingText = { errorClave.takeIf { validar }?.let { Text(it) } },
            visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(confirmar, { confirmar = it }, label = { Text("Confirmar contraseña") },
            leadingIcon = { Text("🔐") }, trailingIcon = { IconoValidacion(errorConfirmar.takeIf { validar }) }, isError = validar && errorConfirmar != null,
            supportingText = { errorConfirmar.takeIf { validar }?.let { Text(it) } },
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
