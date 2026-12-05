package com.example.stockscan.ui.screens.auth

import com.example.stockscan.ui.components.*
import com.example.stockscan.model.ValidacionCuenta
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.example.stockscan.navigation.Destinos
import com.example.stockscan.viewmodel.AuthViewModel
import com.example.stockscan.viewmodel.StockScanViewModel

@Composable
fun PerfilView(navController: NavController, viewModel: StockScanViewModel, authViewModel: AuthViewModel) {
    val auth by authViewModel.uiState.collectAsStateWithLifecycle()
    val cuenta = auth.sesion
    var nombre by rememberSaveable(cuenta?.id) { mutableStateOf(cuenta?.nombre.orEmpty()) }
    var email by rememberSaveable(cuenta?.id) { mutableStateOf(cuenta?.email.orEmpty()) }
    var claveActual by remember(cuenta?.id) { mutableStateOf("") }
    var nuevaClave by remember(cuenta?.id) { mutableStateOf("") }
    var confirmar by remember(cuenta?.id) { mutableStateOf("") }
    var intento by rememberSaveable(cuenta?.id) { mutableStateOf(false) }
    val cambiar = ValidacionCuenta.cambioSolicitado(claveActual, nuevaClave, confirmar)
    val errorNombre = ValidacionCuenta.nombre(nombre)
    val errorEmail = ValidacionCuenta.correo(email)
    val errorActual = if (cambiar) ValidacionCuenta.claveActual(claveActual) else null
    val errorNueva = if (cambiar) ValidacionCuenta.nuevaClave(nuevaClave) else null
    val errorConfirmar = if (cambiar) ValidacionCuenta.confirmacion(nuevaClave, confirmar) else null

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Seccion("Mi perfil")
        if (cuenta == null) {
            Text("No hay una sesión activa. Vuelve a iniciar sesión.")
            TextButton(onClick = { navController.navigate(Destinos.Login.ruta) }) { Text("Ir al acceso") }
            return@Column
        }
        Tarjeta("Rol asignado", "${cuenta.rol} · ${cuenta.username}\nEl rol es administrado por el sistema y no puede modificarse desde el perfil.")
        OutlinedTextField(nombre, { nombre = it }, label = { Text("Nombre completo") },
            leadingIcon = { Text("👤") }, isError = intento && errorNombre != null,
            trailingIcon = { IconoValidacion(errorNombre.takeIf { intento }) },
            supportingText = { errorNombre.takeIf { intento }?.let { Text(it) } },
            singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(email, { email = it }, label = { Text("Correo electrónico") },
            leadingIcon = { Text("✉") }, isError = intento && errorEmail != null,
            trailingIcon = { IconoValidacion(errorEmail.takeIf { intento }) },
            supportingText = { errorEmail.takeIf { intento }?.let { Text(it) } },
            singleLine = true, modifier = Modifier.fillMaxWidth())
        Seccion("Cambiar contraseña (opcional)")
        OutlinedTextField(claveActual, { claveActual = it }, label = { Text("Contraseña actual") },
            leadingIcon = { Text("🔒") }, visualTransformation = PasswordVisualTransformation(),
            isError = intento && errorActual != null,
            trailingIcon = { IconoValidacion(errorActual.takeIf { intento }) },
            supportingText = { errorActual.takeIf { intento }?.let { Text(it) } },
            singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(nuevaClave, { nuevaClave = it }, label = { Text("Nueva contraseña") },
            leadingIcon = { Text("🔐") }, visualTransformation = PasswordVisualTransformation(),
            isError = intento && errorNueva != null,
            trailingIcon = { IconoValidacion(errorNueva.takeIf { intento }) },
            supportingText = { errorNueva.takeIf { intento }?.let { Text(it) } },
            singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(confirmar, { confirmar = it }, label = { Text("Confirmar nueva contraseña") },
            leadingIcon = { Text("🔐") }, visualTransformation = PasswordVisualTransformation(),
            isError = intento && errorConfirmar != null,
            trailingIcon = { IconoValidacion(errorConfirmar.takeIf { intento }) },
            supportingText = { errorConfirmar.takeIf { intento }?.let { Text(it) } },
            singleLine = true, modifier = Modifier.fillMaxWidth())
        auth.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        auth.mensaje?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
        Accion("Guardar cambios", {
            intento = true
            if (listOf(errorNombre, errorEmail, errorActual, errorNueva, errorConfirmar).all { it == null })
                authViewModel.actualizarPerfil(nombre, email, claveActual, nuevaClave, confirmar)
        },
            habilitado = !auth.cargando)
        if (auth.cargando) LinearProgressIndicator(Modifier.fillMaxWidth())
        TextButton(onClick = {
            authViewModel.cerrarSesion()
            viewModel.cerrarSesion()
            navController.navigate(Destinos.Login.ruta) { popUpTo(0) }
        }) { Text("Cerrar sesión") }
        TextButton(onClick = { navController.popBackStack() }) { Text("Volver") }
    }
    LaunchedEffect(cuenta?.nombre) { cuenta?.let { viewModel.actualizarNombreUsuario(it.nombre) } }
    LaunchedEffect(auth.mensaje) {
        if (auth.mensaje == "Perfil actualizado") {
            claveActual = ""
            nuevaClave = ""
            confirmar = ""
            intento = false
        }
    }
}
