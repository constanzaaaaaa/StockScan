package com.example.stockscan.ui.screens.inventory

// Selector de tienda: filtra tiendas y confirma la selección en ViewModel antes de abrir InicioView.

import com.example.stockscan.ui.components.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import java.text.NumberFormat
import java.util.Locale
import com.example.stockscan.navigation.Destinos
import com.example.stockscan.viewmodel.StockScanViewModel

/** Permite elegir solo tiendas habilitadas y navegar al inicio de la aplicación. */
@Composable
fun TiendasView(navController: NavController, viewModel: StockScanViewModel) {
    val e by viewModel.uiState.collectAsStateWithLifecycle()
    val paisEstado by viewModel.paisContexto.collectAsStateWithLifecycle()
    val pais = paisEstado.pais
    LaunchedEffect(Unit) { viewModel.cargarPaisContexto() }
    var busqueda by remember { mutableStateOf("") }
    var filtro by remember { mutableStateOf("Todas") }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Elige tu tienda", fontSize = 27.sp, fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary)
        Text("${e.perfil.descripcion} · ${e.usuario}")
        Seccion("¿Dónde vas a trabajar hoy?")
        Text("La tienda seleccionada define los productos y movimientos de la demo.")
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(
                Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("🇨🇱  Datos de Chile", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text("Información pública consultada mediante REST Countries",
                    style = MaterialTheme.typography.bodySmall)
                when {
                    paisEstado.cargando -> Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                        Text("Consultando información...")
                    }
                    pais != null -> {
                        val datosPais = pais
                        Text("Capital: " + (datosPais.capitales?.firstOrNull() ?: "No disponible"))
                        Text("Región: " + (datosPais.region ?: "No disponible"))
                        Text("Subregión: " + (datosPais.subregion ?: "No disponible"))
                        Text("Población: " + (datosPais.poblacion?.let {
                            NumberFormat.getIntegerInstance(Locale("es", "CL")).format(it)
                        } ?: "No disponible"))
                    }
                    else -> Text(
                        paisEstado.error ?: "Información no disponible.",
                        color = MaterialTheme.colorScheme.error
                    )
                }
                paisEstado.error?.takeIf { paisEstado.pais != null }?.let {
                    Text("No se pudo actualizar: " + it, color = MaterialTheme.colorScheme.error)
                }
                TextButton(
                    onClick = { viewModel.cargarPaisContexto(recargar = true) },
                    enabled = !paisEstado.cargando
                ) {
                    Text(if (paisEstado.pais == null) "Reintentar consulta" else "Actualizar datos")
                }
            }
        }
        OutlinedTextField(value = busqueda, onValueChange = { busqueda = it },
            label = { Text("Buscar tienda o bodega") }, modifier = Modifier.fillMaxWidth())
        RowFiltros(listOf("Todas", "Habilitadas", "Deshabilitadas"), filtro) { filtro = it }
        /** Aplica la búsqueda por tienda o bodega y el filtro de estado. */
        val disponibles = e.tiendas.filter { t ->
            (t.nombre.contains(busqueda, ignoreCase = true) || t.bodega.contains(busqueda, ignoreCase = true) ||
                t.id.contains(busqueda, ignoreCase = true)) && when(filtro) {
                "Habilitadas" -> t.habilitada
                "Deshabilitadas" -> !t.habilitada
                else -> true
            }
        }
        Text("${disponibles.size} tiendas encontradas")
        disponibles.forEach { t ->
            Card(onClick = {
                if (viewModel.seleccionarTienda(t.id)) navController.navigate(Destinos.Inicio.ruta)
            }, enabled = t.habilitada, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.fillMaxWidth().padding(16.dp)) {
                    Text(t.nombre, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Text("${t.id} · Bodega ${t.bodega}")
                    Text(if (t.habilitada) "Habilitada · seleccionable" else "Deshabilitada · bloqueada",
                        color = if (t.habilitada) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
                }
            }
        }
        if (disponibles.isEmpty()) Text("No se encontraron tiendas con estos filtros.")
        Text("Las tiendas deshabilitadas no permiten movimientos ni conteos.",
            style = MaterialTheme.typography.bodySmall)
        if (e.mensaje != null) Text(e.mensaje ?: "", color = MaterialTheme.colorScheme.error)
    }
}
