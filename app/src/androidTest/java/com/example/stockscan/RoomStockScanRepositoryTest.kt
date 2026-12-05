package com.example.stockscan

import android.content.Context
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.stockscan.data.AppDatabase
import com.example.stockscan.model.*
import com.example.stockscan.repository.InventarioPersistido
import com.example.stockscan.repository.RoomStockScanRepository
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Pruebas instrumentadas contra SQLite/Room real en una base en memoria. */
@RunWith(AndroidJUnit4::class)
class RoomStockScanRepositoryTest {
    private lateinit var database: AppDatabase
    private lateinit var repository: RoomStockScanRepository

    @Before fun preparar() {
        val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = RoomStockScanRepository(database)
    }

    @After fun cerrar() {
        database.close()
    }

    @Test fun baseVaciaInicializaDatosDemoUnaSolaVez() = runBlocking {
        val inicial = repository.cargarInventario()
        assertEquals(DatosDemo.tiendas, inicial.tiendas)
        assertEquals(DatosDemo.productos, inicial.productos)
        assertEquals(DatosDemo.existencias, inicial.existencias)

        val segundaLectura = repository.cargarInventario()
        assertEquals(inicial, segundaLectura)
    }

    @Test fun guardaYRecuperaExistenciasMovimientosYAlertas() = runBlocking {
        val inicial = repository.cargarInventario()
        val producto = inicial.productos.first()
        val stock = inicial.existencias.map {
            if (it.tiendaId == "T-01" && it.codigoInterno == producto.codigoInterno) it.copy(cantidad = 13) else it
        }
        val movimiento = Movimiento(
            1, "T-01", producto.codigoInterno, TipoMovimiento.ENTRADA,
            5, 8, 13, "OP-007", "2026-12-05T00:00:00Z", "Prueba Room"
        )
        val alerta = Alerta(
            1, "T-01", producto.codigoInterno, TipoAlerta.REPOSICION,
            "Prueba de persistencia", "EB-001", "2026-12-05T00:00:00Z"
        )

        repository.guardarInventario(inicial.copy(
            existencias = stock,
            movimientos = listOf(movimiento),
            alertas = listOf(alerta)
        ))

        val recuperado = repository.cargarInventario()
        assertEquals(13, recuperado.existencias.first {
            it.tiendaId == "T-01" && it.codigoInterno == producto.codigoInterno
        }.cantidad)
        assertEquals(listOf(movimiento), recuperado.movimientos)
        assertEquals(listOf(alerta), recuperado.alertas)
    }

    @Test fun eliminaExistenciasDeProductosQueYaNoEstanEnCatalogo() = runBlocking {
        val inicial = repository.cargarInventario()
        val restantes = inicial.productos.filterNot { it.codigoInterno == "P-003" }
        repository.guardarInventario(inicial.copy(
            productos = restantes,
            existencias = inicial.existencias.filterNot { it.codigoInterno == "P-003" }
        ))

        val recuperado = repository.cargarInventario()
        assertFalse(recuperado.productos.any { it.codigoInterno == "P-003" })
        assertFalse(recuperado.existencias.any { it.codigoInterno == "P-003" })
    }
}
