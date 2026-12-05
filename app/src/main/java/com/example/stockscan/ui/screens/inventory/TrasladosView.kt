package com.example.stockscan.ui.screens.inventory

// Traslados entre tiendas: reutiliza productos, existencias, movimientos e infraestructura de persistencia existentes.

import com.example.stockscan.ui.components.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.example.stockscan.model.Perfil
import com.example.stockscan.model.ValidacionTraslado
import com.example.stockscan.viewmodel.StockScanViewModel

/** Permite al encargado mover unidades entre tiendas y consultar los traslados registrados. */
@Composable
fun TrasladosView(navController: NavController, viewModel: StockScanViewModel) {
    val e by viewModel.uiState.collectAsStateWithLifecycle()
    var confirmar by remember { mutableStateOf(false) }
    var intento by remember { mutableStateOf(false) }

    Pantalla(navController, viewModel, "Traslados entre tiendas") {
        if (e.perfil != Perfil.TRASLADOS) {
            Text("Acceso exclusivo del encargado de traslados")
            return@Pantalla
        }

        val tiendas = e.tiendas.filter { it.habilitada }
        val origen = tiendas.firstOrNull { it.id == e.trasladoOrigenId }
        val destino = tiendas.firstOrNull { it.id == e.trasladoDestinoId }
        val producto = e.productos.firstOrNull { it.codigoInterno == e.trasladoProductoId }
        val error = viewModel.errorTraslado()
        val campos = ValidacionTraslado.validar(e)
        val errorCantidad = campos.cantidad.takeIf { intento || e.trasladoCantidad.isNotBlank() }

        Seccion("Nuevo traslado")
        Text("Selecciona dónde están los productos y a qué tienda se enviarán.")
        Seccion("Tienda de origen")
        RowFiltros(tiendas.map { it.nombre }, origen?.nombre ?: "") { nombre ->
            tiendas.firstOrNull { it.nombre == nombre }?.let { viewModel.onTrasladoOrigenChange(it.id) }
        }

        ErrorCampo(campos.origen.takeIf { intento })
        Seccion("Tienda de destino")
        val destinos = tiendas.filter { it.id != origen?.id }
        RowFiltros(destinos.map { it.nombre }, destino?.nombre ?: "") { nombre ->
            destinos.firstOrNull { it.nombre == nombre }?.let { viewModel.onTrasladoDestinoChange(it.id) }
        }

        ErrorCampo(campos.destino.takeIf { intento })
        Seccion("Producto")
        RowFiltros(
            e.productos.map { "${it.nombre} · ${it.codigoInterno}" },
            producto?.let { "${it.nombre} · ${it.codigoInterno}" } ?: ""
        ) { opcion ->
            e.productos.firstOrNull { "${it.nombre} · ${it.codigoInterno}" == opcion }
                ?.let { viewModel.onTrasladoProductoChange(it.codigoInterno) }
        }

        ErrorCampo(campos.producto.takeIf { intento })
        OutlinedTextField(
            value = e.trasladoCantidad,
            onValueChange = viewModel::onTrasladoCantidadChange,
            label = { Text("Cantidad de unidades") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            isError = errorCantidad != null,
            trailingIcon = { IconoValidacion(errorCantidad) },
            supportingText = { errorCantidad?.let { Text(it) } },
            modifier = Modifier.fillMaxWidth()
        )

        if (origen != null && destino != null && producto != null) {
            Tarjeta(
                "Disponibilidad",
                "${origen.nombre}: ${e.stockDe(producto, origen.id)} u.\n" +
                    "${destino.nombre}: ${e.stockDe(producto, destino.id)} u."
            )
        }

        Accion("Revisar traslado", {
            intento = true
            if (error == null) confirmar = true
        }, habilitado = !e.guardando && e.inventarioListo)

        Seccion("Historial de traslados")
        val traslados = e.movimientos
            .filter { it.motivo.startsWith("TR-") }
            .groupBy { it.motivo.substringBefore(" · ") }
            .toList()
            .sortedByDescending { (_, movimientos) -> movimientos.maxOfOrNull { it.id } ?: 0 }

        if (traslados.isEmpty()) {
            Text("Todavía no hay traslados registrados.")
        } else {
            traslados.forEach { (id, movimientos) ->
                val salida = movimientos.firstOrNull { it.cantidad < 0 }
                val entrada = movimientos.firstOrNull { it.cantidad > 0 }
                val referencia = salida ?: entrada
                val nombreProducto = e.productos.firstOrNull {
                    it.codigoInterno == referencia?.productoId
                }?.nombre ?: referencia?.productoId ?: "Producto"
                val cantidad = kotlin.math.abs(referencia?.cantidad ?: 0)
                val fecha = salida?.fechaUtc ?: entrada?.fechaUtc ?: ""
                Tarjeta(
                    "$id · $nombreProducto",
                    "$cantidad u.\n" +
                        (salida?.motivo?.substringAfter(" · ") ?: "Salida pendiente") + "\n" +
                        (entrada?.motivo?.substringAfter(" · ") ?: "Recepción pendiente") + "\n" +
                        "$fecha UTC"
                )
            }
        }
    }

    val origen = e.tiendas.firstOrNull { it.id == e.trasladoOrigenId }
    val destino = e.tiendas.firstOrNull { it.id == e.trasladoDestinoId }
    val producto = e.productos.firstOrNull { it.codigoInterno == e.trasladoProductoId }
    if (confirmar && origen != null && destino != null && producto != null) {
        AlertDialog(
            onDismissRequest = { confirmar = false },
            title = { Text("Confirmar traslado") },
            text = {
                Text(
                    "${e.trasladoCantidad} unidades de ${producto.nombre}\n" +
                        "Origen: ${origen.nombre} · ${e.stockDe(producto, origen.id)} → ${e.stockDe(producto, origen.id) - (e.trasladoCantidad.toIntOrNull() ?: 0)} u.\n" +
                        "Destino: ${destino.nombre} · ${e.stockDe(producto, destino.id)} → ${e.stockDe(producto, destino.id) + (e.trasladoCantidad.toIntOrNull() ?: 0)} u."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmar = false
                    viewModel.registrarTraslado()
                }) { Text("Confirmar") }
            },
            dismissButton = {
                TextButton(onClick = { confirmar = false }) { Text("Cancelar") }
            }
        )
    }
}
