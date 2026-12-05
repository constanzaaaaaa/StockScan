package com.example.stockscan.viewmodel

// Centro de estado y reglas: conecta pantallas Compose, InventarioReglas y StockScanRepository.

import com.example.stockscan.model.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.stockscan.remote.PaisExterno
import com.example.stockscan.repository.InventarioPersistido
import com.example.stockscan.repository.RestCountriesRepository
import com.example.stockscan.repository.StockScanRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.update

/** Estado de interfaz de StockScan; los datos de inventario se respaldan mediante Repository + Room. */
data class PaisContextoUiState(
    val cargando: Boolean = false,
    val pais: PaisExterno? = null,
    val error: String? = null
)

class StockScanViewModel(
    private val repository: StockScanRepository,
    private val paisesExternos: RestCountriesRepository? = null,
    private val reportes: com.example.stockscan.repository.ReportesRepository? = null
) : ViewModel() {
    private val _paisContexto = MutableStateFlow(PaisContextoUiState())
    val paisContexto: StateFlow<PaisContextoUiState> = _paisContexto.asStateFlow()

    /** Consulta Chile en REST Countries sin modificar el inventario local ni los microservicios. */
    fun cargarPaisContexto(recargar: Boolean = false) {
        val actual = _paisContexto.value
        if (actual.cargando || (!recargar && actual.pais != null)) return
        val externo = paisesExternos
        if (externo == null) {
            _paisContexto.update { it.copy(error = "La consulta REST Countries no está configurada.") }
            return
        }
        viewModelScope.launch {
            _paisContexto.update { it.copy(cargando = true, error = null) }
            try {
                val resultado = externo.obtenerChile()
                _paisContexto.update {
                    it.copy(
                        cargando = false,
                        pais = resultado,
                        error = if (resultado == null) "REST Countries no devolvió información de Chile." else null
                    )
                }
            } catch (error: kotlinx.coroutines.CancellationException) {
                throw error
            } catch (error: Exception) {
                _paisContexto.update {
                    it.copy(cargando = false, error = "No se pudo consultar REST Countries. Revisa tu conexión.")
                }
            }
        }
    }

    suspend fun generarReporte() = checkNotNull(reportes).generar()
    suspend fun listarReportes() = checkNotNull(reportes).listar()

    /** Flujo mutable interno; las pantallas reciben solo la versión pública de lectura. */
    private val _uiState = MutableStateFlow(
        StockScanModel(tiendas = emptyList(), productos = emptyList(), existencias = emptyList())
    )
    /** Estado observable que las pantallas consumen con collectAsStateWithLifecycle(). */
    val uiState: StateFlow<StockScanModel> = _uiState.asStateFlow()

    /** Carga el servidor o el modo Room local al iniciar. */
    init {
        viewModelScope.launch {
            try {
                val datos = repository.cargarInventario()
                _uiState.update { conInventario(it, datos).copy(
                    persistencia = repository.modo, inventarioListo = true
                ) }
            } catch (error: kotlinx.coroutines.CancellationException) {
                throw error
            } catch (error: Exception) {
                aviso("No se pudo cargar el inventario. Revisa los servicios y reinicia la app.")
                _uiState.update { it.copy(persistencia = "Sin conexión") }
            }
        }
    }

    private fun inventario(e: StockScanModel) =
        InventarioPersistido(e.tiendas, e.productos, e.existencias, e.movimientos, e.alertas)

    private fun conInventario(e: StockScanModel, datos: InventarioPersistido) = e.copy(
        tiendas = datos.tiendas, productos = datos.productos, existencias = datos.existencias,
        movimientos = datos.movimientos, alertas = datos.alertas
    )

    /** Recupera cambios hechos en otra sesión sin reemplazar un conteo en curso. */
    fun recargarInventario() {
        val actual = _uiState.value
        if (actual.guardando || actual.conteo != null) {
            aviso("Termina el guardado o el conteo antes de actualizar")
            return
        }
        _uiState.update { it.copy(guardando = true) }
        viewModelScope.launch {
            try {
                val datos = repository.recargarInventario()
                _uiState.update { e ->
                    conInventario(e, datos).copy(
                        guardando = false, inventarioListo = true, persistencia = repository.modo,
                        productoId = e.productoId?.takeIf { id -> datos.productos.any { it.codigoInterno == id } },
                        tiendaId = e.tiendaId?.takeIf { id -> datos.tiendas.any { it.id == id && it.habilitada } },
                        mensaje = "Inventario actualizado"
                    )
                }
            } catch (error: kotlinx.coroutines.CancellationException) {
                throw error
            } catch (error: Exception) {
                _uiState.update { it.copy(guardando = false, mensaje = "No se pudo actualizar el inventario") }
            }
        }
    }

    private fun disponible(): Boolean {
        if (!_uiState.value.inventarioListo || _uiState.value.guardando) {
            aviso("Espera a que termine la carga o el guardado")
            return false
        }
        return true
    }

    /** Guarda una operación a la vez; si falla, restaura el inventario y avisa. */
    private fun aplicarCambio(
        alGuardar: () -> Unit = {},
        cambio: (StockScanModel) -> StockScanModel
    ): Boolean {
        if (!disponible()) return false
        val anterior = _uiState.value
        val nuevo = cambio(anterior)
        _uiState.update { nuevo.copy(guardando = true, mensaje = "Guardando cambios…") }
        viewModelScope.launch {
            try {
                repository.guardarInventario(inventario(nuevo))
                _uiState.update { it.copy(guardando = false, mensaje = nuevo.mensaje) }
                alGuardar()
            } catch (error: kotlinx.coroutines.CancellationException) {
                throw error
            } catch (error: Exception) {
                val remoto = repository.modo.startsWith("REMOTO")
                _uiState.update {
                    conInventario(it, inventario(anterior)).copy(guardando = false,
                        conteo = anterior.conteo,
                        inventarioListo = !remoto,
                        mensaje = if (remoto) "Guardado remoto no confirmado. Actualiza el inventario para consultar el servidor."
                        else "No se guardaron los cambios locales.")
                }
            }
        }
        return true
    }

    /** Genera la fecha UTC usada en movimientos, alertas y conteos. */
    private fun ahoraUtc(): String = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }.format(Date())
    /** Publica un mensaje temporal que Pantalla muestra en la interfaz. */
    private fun aviso(mensaje: String) { _uiState.update { it.copy(mensaje = mensaje) } }
    /** Quita el mensaje temporal después de que el usuario lo cierre. */
    fun limpiarMensaje() { _uiState.update { it.copy(mensaje = null) } }
    /** Establece la sesión devuelta por el backend; el rol nunca se selecciona desde la interfaz. */
    fun establecerSesion(perfil: Perfil, usuario: String, nombre: String) {
        _uiState.update { it.copy(
            perfil = perfil, usuario = usuario, nombreUsuario = nombre, clave = "", mensaje = null,
            trasladoOrigenId = null, trasladoDestinoId = null, trasladoProductoId = null, trasladoCantidad = ""
        ) }
    }

    /** Refleja el nombre actualizado desde Mi perfil sin alterar el rol de la sesión. */
    fun actualizarNombreUsuario(nombre: String) {
        _uiState.update { it.copy(nombreUsuario = nombre) }
    }

    /** Restablece sesión, selección y formularios antes de volver al login. */
    fun cerrarSesion() {
        _uiState.update { it.copy(perfil = Perfil.OPERADOR, usuario = Perfil.OPERADOR.codigo,
            nombreUsuario = "", clave = "", tiendaId = null, productoId = null, busqueda = "", codigoManual = "",
            mensaje = null, conteo = null, movimientoTipo = TipoMovimiento.ENTRADA,
            movimientoCantidad = "", movimientoMotivo = "", filtroHistorial = "",
            trasladoOrigenId = null, trasladoDestinoId = null, trasladoProductoId = null, trasladoCantidad = "") }
    }
    /** Acepta solo tiendas habilitadas y reinicia selección de producto y conteo. */
    fun seleccionarTienda(id: String): Boolean {
        val t = _uiState.value.tiendas.find { it.id == id }
        if (t?.habilitada != true) { aviso("Esta tienda está deshabilitada"); return false }
        _uiState.update { it.copy(tiendaId = id, productoId = null, busqueda = "", conteo = null, mensaje = null) }
        return true
    }
    /** Actualiza el texto que StockScanModel usa para filtrar productos. */
    fun onBusquedaChange(s: String) { _uiState.update { it.copy(busqueda = s) } }
    /** Normaliza el código manual para buscar solo dígitos. */
    fun onCodigoManualChange(s: String) { _uiState.update { it.copy(codigoManual = s.filter(Char::isDigit), mensaje = null) } }
    /** Guarda el producto activo que consultan DetalleView y MovimientoView. */
    fun seleccionarProducto(id: String) { _uiState.update { it.copy(productoId = id, mensaje = null) } }
    /** Busca el código de barras en el catálogo y selecciona el producto encontrado. */
    fun buscarCodigo(): Boolean {
        val e = _uiState.value
        val p = e.productos.find { it.codigoBarras == e.codigoManual }
        if (p == null) { aviso("Producto no encontrado; revisa el código"); return false }
        seleccionarProducto(p.codigoInterno)
        return true
    }
    /** Recibe el resultado de CamaraCodigoBarras a través de EscanearView. */
    fun codigoEscaneado(codigo: String): Boolean {
        onCodigoManualChange(codigo)
        return buscarCodigo()
    }
    /** Cambia el tipo de operación y limpia la cantidad anterior. */
    fun onTipoMovimiento(tipo: TipoMovimiento) { _uiState.update { it.copy(movimientoTipo = tipo, movimientoCantidad = "", mensaje = null) } }
    /** Actualiza la cantidad ingresada en MovimientoView. */
    fun onCantidadMovimiento(s: String) { _uiState.update { it.copy(movimientoCantidad = s.filterIndexed { index, c -> c.isDigit() || (index == 0 && c == '-') }, mensaje = null) } }
    /** Actualiza el motivo que acompaña un ajuste o movimiento. */
    fun onMotivoMovimiento(s: String) { _uiState.update { it.copy(movimientoMotivo = s, mensaje = null) } }
    /** Calcula la cantidad final para la vista previa del formulario. */
    fun resultadoMovimiento(): Int? {
        val e = _uiState.value
        return InventarioReglas.calcularNuevoStock(e.productoActual()?.let { e.stockDe(it) } ?: 0,
            e.movimientoTipo, e.movimientoCantidad.toIntOrNull() ?: return null)
    }
    /** Valida permisos y reglas; actualiza stock y crea el registro de auditoría. */
    fun registrarMovimiento(): Boolean {
        if (!disponible()) return false
        val e = _uiState.value
        if (e.perfil != Perfil.OPERADOR || e.tiendaActual()?.habilitada != true) { aviso("Acción no permitida para este perfil o tienda"); return false }
        val p = e.productoActual() ?: run { aviso("Selecciona un producto"); return false }
        val actual = e.stockDe(p)
        val cantidad = e.movimientoCantidad.toIntOrNull()
        val error = InventarioReglas.validarMovimiento(actual, e.movimientoTipo, cantidad, e.movimientoMotivo)
        if (error != null) { aviso(error); return false }
        val nuevo = InventarioReglas.calcularNuevoStock(actual, e.movimientoTipo, cantidad!!) ?: return false
        val movimiento = Movimiento(e.movimientos.size + 1, e.tiendaId!!, p.codigoInterno, e.movimientoTipo,
            nuevo - actual, actual, nuevo, e.usuario, ahoraUtc(), e.movimientoMotivo.trim())
        return aplicarCambio { it.copy(existencias = cambiarStock(it.existencias, e.tiendaId, p.codigoInterno, nuevo),
            movimientos = listOf(movimiento) + it.movimientos, movimientoCantidad = "", movimientoMotivo = "",
            mensaje = "Movimiento registrado: ${actual} → ${nuevo} u.") }
    }
    /** Reemplaza la existencia de un producto en una tienda sin alterar las demás. */
    private fun cambiarStock(lista: List<Existencia>, tienda: String, codigo: String, nuevo: Int): List<Existencia> =
        lista.filterNot { it.tiendaId == tienda && it.codigoInterno == codigo } + Existencia(tienda, codigo, nuevo)

    /** Crea una sesión temporal con una copia del stock actual de la tienda. */
    fun iniciarConteo(): Boolean {
        if (!disponible()) return false
        val e = _uiState.value
        if (e.perfil != Perfil.OPERADOR || e.tiendaActual()?.habilitada != true) { aviso("No se puede iniciar el conteo"); return false }
        _uiState.update { it.copy(conteo = Conteo(it.siguienteConteoId, e.tiendaId!!, ahoraUtc(), System.currentTimeMillis(),
            e.productos.associate { p -> p.codigoInterno to e.stockDe(p) }), siguienteConteoId = it.siguienteConteoId + 1, mensaje = null) }
        return true
    }
    /** Suma una unidad al producto reconocido durante un conteo físico. */
    fun leerEnConteo(codigoBarras: String): Boolean {
        val e = _uiState.value
        val p = e.productos.find { it.codigoBarras == codigoBarras }
        if (p == null) { aviso("Producto no encontrado"); return false }
        val c = e.conteo ?: return false
        if (c.enRevision) return false
        _uiState.update { it.copy(conteo = c.copy(contados = c.contados + (p.codigoInterno to ((c.contados[p.codigoInterno] ?: 0) + 1))),
            mensaje = "${p.nombre}: +1 unidad contada") }
        return true
    }
    /** Guarda la cantidad contada manualmente para un producto. */
    fun fijarCantidad(id: String, valor: String) {
        val c = _uiState.value.conteo ?: return
        if (c.enRevision) return
        val numero = valor.toIntOrNull()
        if (numero == null || numero < 0) { aviso("El conteo debe ser un entero mayor o igual a 0"); return }
        _uiState.update { it.copy(conteo = c.copy(contados = c.contados + (id to numero)), mensaje = null) }
    }
    /** Elimina la cantidad manual mientras el conteo no esté en revisión. */
    fun limpiarCantidadConteo(id: String) {
        val c = _uiState.value.conteo ?: return
        if (!c.enRevision) _uiState.update { it.copy(conteo = c.copy(contados = c.contados - id)) }
    }
    /** Verifica que todos los productos estén contados y bloquea nuevas ediciones. */
    fun revisarConteo(): Boolean {
        val e = _uiState.value
        val c = e.conteo ?: return false
        if (c.contados.size != e.productos.size) { aviso("Debes contar los ${e.productos.size} productos antes de cerrar"); return false }
        _uiState.update { it.copy(conteo = c.copy(enRevision = true), mensaje = null) }
        return true
    }
    /** Descarta la sesión temporal sin modificar las existencias. */
    fun cancelarConteo() { _uiState.update { it.copy(conteo = null, mensaje = "Conteo descartado sin afectar el stock") } }
    /** Aplica diferencias al stock y crea movimientos y alertas de auditoría. */
    fun confirmarConteo(): Boolean {
        if (!disponible()) return false
        val e = _uiState.value
        val c = e.conteo ?: return false
        if (!c.enRevision || e.perfil != Perfil.OPERADOR || e.tiendaId != c.tiendaId || e.tiendaActual()?.habilitada != true) return false
        if (e.productos.any { p -> e.stockDe(p) != c.stockInicial[p.codigoInterno] }) {
            aviso("El stock cambió durante el conteo; cancela y vuelve a contar")
            return false
        }
        val diferencias = e.diferenciasConteo()
        var listaStock = e.existencias
        val nuevosMovimientos = mutableListOf<Movimiento>()
        val nuevasAlertas = mutableListOf<Alerta>()
        diferencias.forEach { (id, diferencia) ->
            val antes = c.stockInicial[id] ?: 0
            val despues = c.contados[id] ?: 0
            listaStock = cambiarStock(listaStock, c.tiendaId, id, despues)
            nuevosMovimientos.add(Movimiento(e.movimientos.size + nuevosMovimientos.size + 1, c.tiendaId, id,
                TipoMovimiento.CONTEO, diferencia, antes, despues, e.usuario, ahoraUtc(), "Conteo C-${c.id}"))
            nuevasAlertas.add(Alerta(e.alertas.size + nuevasAlertas.size + 1, c.tiendaId, id,
                TipoAlerta.DESCALCE, "Conteo C-${c.id}: $antes → $despues (${if (diferencia > 0) "+" else ""}$diferencia u.)",
                e.usuario, ahoraUtc()))
        }
        return aplicarCambio { it.copy(existencias = listaStock, movimientos = nuevosMovimientos.reversed() + it.movimientos,
            alertas = nuevasAlertas + it.alertas, conteo = null,
            mensaje = "Conteo confirmado: ${diferencias.size} diferencias registradas") }
    }
    /** Registra una alerta de reposición; no suma unidades al inventario. */
    fun declararReposicion(id: String, motivo: String): Boolean {
        if (!disponible()) return false
        val e = _uiState.value
        if (e.perfil != Perfil.BODEGA || e.tiendaActual()?.habilitada != true) { aviso("Solo el encargado puede declarar reposición"); return false }
        if (motivo.isBlank()) { aviso("Escribe el motivo de reposición"); return false }
        if (e.productos.none { it.codigoInterno == id }) { aviso("Producto no encontrado"); return false }
        val a = Alerta(e.alertas.size + 1, e.tiendaId!!, id, TipoAlerta.REPOSICION, motivo.trim(), e.usuario, ahoraUtc())
        return aplicarCambio { it.copy(alertas = listOf(a) + it.alertas, mensaje = "Reposición declarada (no suma stock)") }
    }
    /** Marca una alerta como resuelta desde AlertasView. */
    fun resolverAlerta(id: Int) {
        if (_uiState.value.perfil != Perfil.BODEGA || !disponible()) return
        aplicarCambio { it.copy(alertas = it.alertas.map { a -> if (a.id == id) a.copy(resuelta = true) else a }, mensaje = "Alerta resuelta") }
    }
    /** Habilita o bloquea una tienda desde el panel gerencial. */
    fun cambiarEstadoTienda(id: String): Boolean {
        if (!disponible()) return false
        val e = _uiState.value
        if (e.perfil != Perfil.GERENCIAL) return false
        val tienda = e.tiendas.find { it.id == id } ?: return false
        return aplicarCambio { it.copy(tiendas = it.tiendas.map { t -> if (t.id == id) t.copy(habilitada = !tienda.habilitada) else t },
            mensaje = "Estado de ${tienda.nombre} actualizado") }
    }
    /** Crea o actualiza el catálogo y evita códigos de barras duplicados. */
    fun guardarProducto(id: String, nombre: String, barras: String, categoria: String, descripcion: String, minimo: String): Boolean {
        if (!disponible()) return false
        val e = _uiState.value
        if (e.perfil != Perfil.GERENCIAL || (id.isNotBlank() && e.productos.none { it.codigoInterno == id })) return false
        val min = minimo.toIntOrNull()
        // Misma regla que FormularioProductoModel: al menos 3 caracteres en el nombre, sin contar espacios extremos.
        if (nombre.trim().length < 3) { aviso("Ingresa al menos 3 caracteres para el nombre del producto"); return false }
        if (barras.isBlank() || categoria.isBlank() || min == null || min < 0) { aviso("Revisa barras, categoría y mínimo"); return false }
        if (!barras.all(Char::isDigit)) { aviso("El código de barras debe ser numérico"); return false }
        if (e.productos.any { it.codigoBarras == barras && it.codigoInterno != id }) { aviso("Código de barras duplicado"); return false }
        val numero = (e.productos.mapNotNull { it.codigoInterno.removePrefix("P-").substringBefore("-").toIntOrNull() }.maxOrNull() ?: 0) + 1
        val codigo = id.ifBlank { "P-${numero.toString().padStart(3, '0')}-${java.util.UUID.randomUUID().toString().take(8)}" }
        val producto = Producto(codigo, barras, nombre, categoria, descripcion, min)
        return aplicarCambio { it.copy(productos = if (id.isBlank()) it.productos + producto else it.productos.map { p -> if (p.codigoInterno == id) producto else p },
            mensaje = "Producto guardado") }
    }
    /** Elimina solo productos sin stock ni registros históricos. */
    fun eliminarProducto(id: String): Boolean {
        if (!disponible()) return false
        val e = _uiState.value
        if (e.perfil != Perfil.GERENCIAL || e.productos.none { it.codigoInterno == id }) return false
        if (e.existencias.any { it.codigoInterno == id && it.cantidad != 0 } ||
            e.movimientos.any { it.productoId == id } || e.alertas.any { it.productoId == id }) {
            aviso("No puedes eliminar productos con stock o historial")
            return false
        }
        return aplicarCambio { it.copy(productos = it.productos.filterNot { p -> p.codigoInterno == id },
            existencias = it.existencias.filterNot { x -> x.codigoInterno == id },
            productoId = null, mensaje = "Producto eliminado") }
    }
    /** Selecciona la tienda desde la que saldrán las unidades. */
    fun onTrasladoOrigenChange(id: String) {
        _uiState.update { it.copy(
            trasladoOrigenId = id,
            trasladoDestinoId = it.trasladoDestinoId?.takeIf { destino -> destino != id },
            mensaje = null
        ) }
    }
    /** Selecciona la tienda que recibirá las unidades. */
    fun onTrasladoDestinoChange(id: String) {
        _uiState.update { it.copy(trasladoDestinoId = id, mensaje = null) }
    }
    /** Selecciona el producto que se trasladará. */
    fun onTrasladoProductoChange(id: String) {
        _uiState.update { it.copy(trasladoProductoId = id, mensaje = null) }
    }
    /** Acepta únicamente cantidades enteras positivas en el formulario. */
    fun onTrasladoCantidadChange(valor: String) {
        _uiState.update { it.copy(trasladoCantidad = valor.filter(Char::isDigit), mensaje = null) }
    }

    /** Explica por qué un traslado no puede confirmarse. */
    fun errorTraslado(): String? {
        val e = _uiState.value
        if (!e.inventarioListo) return "El inventario todavía no está listo"
        if (e.guardando) return "Espera a que termine el guardado"
        if (e.perfil != Perfil.TRASLADOS) return "Acción exclusiva del encargado de traslados"
        val origenId = e.trasladoOrigenId ?: return "Selecciona la tienda de origen"
        val origen = e.tiendas.firstOrNull { it.id == origenId }
            ?: return "La tienda de origen no existe"
        if (!origen.habilitada) return "La tienda de origen está deshabilitada"
        val destinoId = e.trasladoDestinoId ?: return "Selecciona la tienda de destino"
        if (origenId == destinoId) return "El origen y el destino deben ser diferentes"
        val destino = e.tiendas.firstOrNull { it.id == destinoId }
            ?: return "La tienda de destino no existe"
        if (!destino.habilitada) return "La tienda de destino está deshabilitada"
        val productoId = e.trasladoProductoId ?: return "Selecciona un producto"
        val producto = e.productos.firstOrNull { it.codigoInterno == productoId }
            ?: return "El producto seleccionado no existe"
        val cantidad = e.trasladoCantidad.toIntOrNull()
            ?: return "Ingresa una cantidad entera"
        if (cantidad <= 0) return "La cantidad debe ser mayor que cero"
        val stockOrigen = e.stockDe(producto, origen.id)
        if (cantidad > stockOrigen) return "Stock insuficiente en ${origen.nombre}: hay $stockOrigen unidades"
        val stockDestino = e.stockDe(producto, destino.id)
        if (stockDestino.toLong() + cantidad.toLong() > Int.MAX_VALUE.toLong()) {
            return "La cantidad supera el límite de existencias"
        }
        return null
    }

    /**
     * Traslada stock entre dos tiendas en una sola escritura del Repository.
     * Reutiliza los movimientos de salida y entrada para mantener el historial actual y evitar migrar Room.
     */
    fun registrarTraslado(): Boolean {
        if (!disponible()) return false
        val e = _uiState.value
        val error = errorTraslado()
        if (error != null) { aviso(error); return false }

        val origen = e.tiendas.first { it.id == e.trasladoOrigenId }
        val destino = e.tiendas.first { it.id == e.trasladoDestinoId }
        val producto = e.productos.first { it.codigoInterno == e.trasladoProductoId }
        val cantidad = e.trasladoCantidad.toInt()
        val stockOrigen = e.stockDe(producto, origen.id)
        val stockDestino = e.stockDe(producto, destino.id)
        val nuevoOrigen = stockOrigen - cantidad
        val nuevoDestino = stockDestino + cantidad
        val primerId = (e.movimientos.maxOfOrNull { it.id } ?: 0) + 1
        val idTraslado = "TR-${primerId.toString().padStart(4, '0')}"
        val fecha = ahoraUtc()
        val salida = Movimiento(
            primerId, origen.id, producto.codigoInterno, TipoMovimiento.SALIDA,
            -cantidad, stockOrigen, nuevoOrigen, e.usuario, fecha,
            "$idTraslado · Traslado: salida a ${destino.nombre}"
        )
        val entrada = Movimiento(
            primerId + 1, destino.id, producto.codigoInterno, TipoMovimiento.ENTRADA,
            cantidad, stockDestino, nuevoDestino, e.usuario, fecha,
            "$idTraslado · Traslado: recepción desde ${origen.nombre}"
        )
        return aplicarCambio(
            cambio = { actual -> actual.copy(
                existencias = cambiarStock(
                    cambiarStock(actual.existencias, origen.id, producto.codigoInterno, nuevoOrigen),
                    destino.id, producto.codigoInterno, nuevoDestino
                ),
                movimientos = listOf(entrada, salida) + actual.movimientos,
                mensaje = "Traslado $idTraslado registrado: $cantidad u. de ${origen.nombre} a ${destino.nombre}"
            ) },
            alGuardar = { _uiState.update { it.copy(trasladoCantidad = "", trasladoProductoId = null) } }
        )
    }

    /** Actualiza el texto de búsqueda usado por HistorialView, incluido el motivo del movimiento. */
    fun onFiltroHistorial(s: String) { _uiState.update { it.copy(filtroHistorial = s) } }
}
