package com.example.stockscan.ui.screens.inventory

// Pantalla de conteo físico: usa la sesión temporal del ViewModel y permite contar por cámara o ingreso manual.

import com.example.stockscan.ui.components.*
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.*
import kotlinx.coroutines.delay
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.example.stockscan.navigation.Destinos
import com.example.stockscan.model.InventarioReglas
import com.example.stockscan.viewmodel.StockScanViewModel

/** Muestra el avance del conteo y envía cantidades a StockScanViewModel. */
@Composable
fun ConteoView(navController: NavController, viewModel: StockScanViewModel) {
    val e by viewModel.uiState.collectAsStateWithLifecycle()
    val c = e.conteo
    var codigo by remember { mutableStateOf("") }
    var intentoCodigo by remember(c?.id) { mutableStateOf(false) }
    var intentoCierre by remember(c?.id) { mutableStateOf(false) }
    val invalidos = remember(c?.id) { mutableStateMapOf<String, String>() }
    val errorCodigo = InventarioReglas.errorCodigo(codigo, e.productos).takeIf { intentoCodigo }
    var transcurrido by remember(c?.id) { mutableLongStateOf(0L) }
    /** Actualiza el cronómetro mientras exista una sesión de conteo activa. */
    LaunchedEffect(c?.id) {
        while (c != null) { transcurrido = (System.currentTimeMillis() - c.inicioMillis) / 1000; delay(1000) }
    }
    Pantalla(navController, viewModel, "Conteo físico") {
        if (c == null) { Text("No hay conteo en curso"); Accion("Iniciar conteo", { viewModel.iniciarConteo() }); return@Pantalla }
        Tarjeta("Sesión C-${c.id}", "${c.contados.size} de ${e.productos.size} productos contados")
        Text("Tiempo transcurrido: ${transcurrido / 60} min ${transcurrido % 60} s")
        /** Abre EscanearView para reutilizar CamaraCodigoBarras durante el conteo. */
        Accion("Leer con la cámara", { navController.irA(Destinos.Escanear.ruta) })
        Text("Escaneos repetidos agregan +1. Puedes fijar una cantidad manualmente.")
        OutlinedTextField(value = codigo, onValueChange = { codigo = it.filter(Char::isDigit) },
            label = { Text("Código leído / ingreso manual") },
            isError = errorCodigo != null, trailingIcon = { IconoValidacion(errorCodigo) },
            supportingText = { errorCodigo?.let { Text(it) } },
            modifier = Modifier.fillMaxWidth())
        Accion("Agregar +1 por código", {
            intentoCodigo = true
            if (InventarioReglas.errorCodigo(codigo, e.productos) == null && viewModel.leerEnConteo(codigo)) {
                invalidos.remove(e.productos.first { it.codigoBarras == codigo }.codigoInterno)
                codigo = ""
                intentoCodigo = false
            }
        }, habilitado = !c.enRevision)
        e.productos.forEach { p ->
            Text("${p.nombre} · ${p.codigoInterno} · registrado en la demo ${c.stockInicial[p.codigoInterno]} u.")
            val valor = invalidos[p.codigoInterno] ?: c.contados[p.codigoInterno]?.toString().orEmpty()
            val errorCantidad = InventarioReglas.errorCantidadConteo(valor)
                .takeIf { intentoCierre || invalidos.containsKey(p.codigoInterno) }
            OutlinedTextField(value = valor,
                onValueChange = {
                    when {
                        it.isEmpty() -> {
                            invalidos.remove(p.codigoInterno)
                            viewModel.limpiarCantidadConteo(p.codigoInterno)
                        }
                        InventarioReglas.errorCantidadConteo(it) != null -> invalidos[p.codigoInterno] = it
                        else -> {
                            invalidos.remove(p.codigoInterno)
                            viewModel.fijarCantidad(p.codigoInterno, it)
                        }
                    }
                },
                enabled = !c.enRevision, isError = errorCantidad != null,
                trailingIcon = { IconoValidacion(errorCantidad) },
                supportingText = { errorCantidad?.let { Text(it) } },
                label = { Text("Cantidad contada") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
            TextButton(onClick = {
                invalidos.remove(p.codigoInterno)
                viewModel.leerEnConteo(p.codigoBarras)
            }, enabled = !c.enRevision) { Text("+1 unidad contada") }
            HorizontalDivider()
        }
        Tarjeta("Antes de confirmar", "El stock NO cambia hasta revisar el resumen del conteo.")
        /** Pasa al resumen sin modificar stock; la confirmación se hace en ResumenConteoView. */
        Accion("Cerrar y revisar conteo", {
            intentoCierre = true
            if (invalidos.isEmpty() && viewModel.revisarConteo())
                navController.irA(Destinos.ResumenConteo.ruta)
        }, habilitado = !e.guardando)
        OutlinedButton(onClick = { viewModel.cancelarConteo(); navController.irA(Destinos.Inicio.ruta) },
            modifier = Modifier.fillMaxWidth()) { Text("Cancelar conteo (sin guardar)") }
    }
}
