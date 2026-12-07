package com.example.stockscan.ui.screens.auth

import com.example.stockscan.ui.components.*
import com.example.stockscan.model.ValidacionCuenta
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.example.stockscan.model.Perfil
import com.example.stockscan.navigation.Destinos
import com.example.stockscan.viewmodel.AuthViewModel
import com.example.stockscan.viewmodel.StockScanViewModel

@Composable
fun LoginView(navController: NavController, viewModel: StockScanViewModel, authViewModel: AuthViewModel) {
    val auth by authViewModel.uiState.collectAsStateWithLifecycle()
    var identificador by rememberSaveable { mutableStateOf("") }
    var clave by remember { mutableStateOf("") }
    var intento by rememberSaveable { mutableStateOf(false) }
    val errorUsuario = ValidacionCuenta.identificador(identificador)
    val errorClave = ValidacionCuenta.claveAcceso(clave)
    val visibleUsuario = errorUsuario.takeIf { intento }
    val visibleClave = errorClave.takeIf { intento }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Spacer(Modifier.height(12.dp))
        Surface(color = MaterialTheme.colorScheme.primary, shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.fillMaxWidth().padding(22.dp)) {
                Text("StockScan", color = MaterialTheme.colorScheme.onPrimary, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                Text("Multi-Tienda", color = MaterialTheme.colorScheme.onPrimary)
                Spacer(Modifier.height(18.dp))
                Text("Tu inventario, siempre al día", color = MaterialTheme.colorScheme.onPrimary, fontSize = 23.sp, fontWeight = FontWeight.SemiBold)
                Text("Escanea, cuenta y consulta el stock de cada tienda.", color = MaterialTheme.colorScheme.onPrimary)
            }
        }
        Seccion("Iniciar sesión")
        OutlinedTextField(identificador, { identificador = it; authViewModel.limpiarMensajes() },
            label = { Text("Usuario o correo") }, leadingIcon = { Text("👤") },
            trailingIcon = { IconoValidacion(visibleUsuario, errorUsuario == null) },
            singleLine = true, isError = visibleUsuario != null,
            supportingText = { visibleUsuario?.let { Text(it) } },
            modifier = Modifier.fillMaxWidth())
        OutlinedTextField(clave, { clave = it; authViewModel.limpiarMensajes() },
            label = { Text("Contraseña") }, leadingIcon = { Text("🔒") },
            singleLine = true, visualTransformation = PasswordVisualTransformation(),
            isError = visibleClave != null, trailingIcon = { IconoValidacion(visibleClave) },
            supportingText = { visibleClave?.let { Text(it) } }, modifier = Modifier.fillMaxWidth())
        auth.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        auth.mensaje?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
        Accion("Ingresar", {
            intento = true
            if (errorUsuario == null && errorClave == null) authViewModel.iniciarSesion(identificador, clave) { cuenta ->
                val rol = Perfil.entries.firstOrNull { it.name == cuenta.rol }
                if (rol == null) authViewModel.cerrarSesion()
                else {
                    viewModel.establecerSesion(rol, cuenta.username, cuenta.nombre)
                    navController.navigate(Destinos.Tiendas.ruta) {
                        popUpTo(Destinos.Login.ruta) { inclusive = true }
                    }
                }
            }
        }, habilitado = !auth.cargando)
        if (auth.cargando) LinearProgressIndicator(Modifier.fillMaxWidth())
        val indicacionClave = if (com.example.stockscan.BuildConfig.CLOUD_BACKEND)
            "Backend HTTPS en nube · Solicita la clave al equipo."
        else "Contraseña inicial: Demo-2026"
        Tarjeta("Cuentas de demostración", "OP-007 · Operador\nEB-001 · Bodega\nGE-001 · Gerencia\nET-001 · Traslados\n$indicacionClave")
        TextButton(onClick = { navController.navigate(Destinos.Registro.ruta) }) { Text("Crear una cuenta") }
        TextButton(onClick = { navController.navigate(Destinos.Recuperacion.ruta) }) { Text("Olvidé mi contraseña") }
        Text("DSY1105 · Grupo 6 · Datos de demostración", style = MaterialTheme.typography.labelSmall)
    }
}
