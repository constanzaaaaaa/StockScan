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
import com.example.stockscan.navigation.Destinos
import com.example.stockscan.viewmodel.AuthViewModel

@Composable
fun RecuperacionView(navController: NavController, authViewModel: AuthViewModel) {
    val auth by authViewModel.uiState.collectAsStateWithLifecycle()
    var identificador by rememberSaveable { mutableStateOf("") }
    var codigo by rememberSaveable { mutableStateOf("") }
    var nuevaClave by rememberSaveable { mutableStateOf("") }
    var confirmar by rememberSaveable { mutableStateOf("") }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Seccion("Recuperar contraseña")
        Text("Solicita un código temporal con tu usuario o correo registrado.")
        OutlinedTextField(identificador, { identificador = it; authViewModel.limpiarMensajes() },
            label = { Text("Usuario o correo") }, leadingIcon = { Text("✉") },
            singleLine = true, modifier = Modifier.fillMaxWidth())
        Accion("Solicitar código", { authViewModel.solicitarRecuperacion(identificador) },
            habilitado = !auth.cargando && identificador.isNotBlank())
        auth.codigoDemo?.let { demo ->
            Tarjeta("Código de recuperación de demostración", "$demo\nVence en 10 minutos. No hay proveedor de correo configurado; el código se muestra aquí explícitamente.")
        }
        OutlinedTextField(codigo, { codigo = it.filter(Char::isDigit) },
            label = { Text("Código de 6 dígitos") }, leadingIcon = { Text("🔢") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(nuevaClave, { nuevaClave = it }, label = { Text("Nueva contraseña") },
            leadingIcon = { Text("🔒") }, visualTransformation = PasswordVisualTransformation(),
            singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(confirmar, { confirmar = it }, label = { Text("Confirmar nueva contraseña") },
            leadingIcon = { Text("🔐") }, visualTransformation = PasswordVisualTransformation(),
            singleLine = true, modifier = Modifier.fillMaxWidth())
        auth.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        auth.mensaje?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
        Accion("Restablecer contraseña", {
            authViewModel.restablecerClave(identificador, codigo, nuevaClave, confirmar)
        }, habilitado = !auth.cargando && codigo.length == 6 && nuevaClave.isNotBlank() && confirmar.isNotBlank())
        if (auth.cargando) LinearProgressIndicator(Modifier.fillMaxWidth())
        TextButton(onClick = { navController.navigate(Destinos.Login.ruta) { popUpTo(Destinos.Login.ruta) { inclusive = true } } }) {
            Text("Volver al inicio de sesión")
        }
    }
}
