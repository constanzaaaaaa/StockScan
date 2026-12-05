package com.example.stockscan

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertExists
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.navigation.compose.rememberNavController
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.stockscan.model.*
import com.example.stockscan.remote.*
import com.example.stockscan.repository.*
import com.example.stockscan.ui.screens.auth.LoginView
import com.example.stockscan.ui.screens.auth.RegistroView
import com.example.stockscan.viewmodel.AuthViewModel
import com.example.stockscan.viewmodel.StockScanViewModel
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Comprueba que los formularios de acceso y registro se renderizan en Compose. */
@RunWith(AndroidJUnit4::class)
class AuthScreensComposeTest {
    @get:Rule val compose = createComposeRule()

    private class InventarioFake : StockScanRepository {
        private val datos = InventarioPersistido(
            DatosDemo.tiendas, DatosDemo.productos, DatosDemo.existencias, emptyList(), emptyList()
        )
        override suspend fun cargarInventario() = datos
        override suspend fun guardarInventario(datos: InventarioPersistido) = Unit
    }

    private class CuentasFake : CuentaRepository {
        private val cuenta = AuthResponse(
            "USR-1", "demo", "Usuario Demo", "demo@example.test", "OPERADOR", "token"
        )
        override suspend fun ingresar(identificador: String, clave: String) = cuenta
        override suspend fun registrar(nombre: String, username: String, email: String, clave: String) = cuenta
        override suspend fun solicitarRecuperacion(identificador: String) =
            RecuperacionResponse("Código de demostración", "123456", 600)
        override suspend fun restablecerClave(identificador: String, codigo: String, nuevaClave: String) = Unit
        override suspend fun actualizarPerfil(nombre: String, email: String, claveActual: String, nuevaClave: String) = cuenta
        override suspend fun cerrarSesion() = Unit
    }

    @Test fun loginMuestraCamposYAccesosDeRegistroYRecuperacion() {
        val inventario = StockScanViewModel(InventarioFake())
        val auth = AuthViewModel(CuentasFake())

        compose.setContent {
            MaterialTheme {
                LoginView(rememberNavController(), inventario, auth)
            }
        }

        compose.onNodeWithText("Iniciar sesión").assertExists()
        compose.onNodeWithText("Usuario o correo").assertExists()
        compose.onNodeWithText("Contraseña").assertExists()
        compose.onNodeWithText("Crear una cuenta").assertExists()
        compose.onNodeWithText("Olvidé mi contraseña").assertExists()
    }

    @Test fun loginVacioMuestraErroresDeAmbosCampos() {
        val inventario = StockScanViewModel(InventarioFake())
        val auth = AuthViewModel(CuentasFake())
        compose.setContent {
            MaterialTheme { LoginView(rememberNavController(), inventario, auth) }
        }
        compose.onNodeWithText("Ingresar").performScrollTo().performClick()
        compose.onNodeWithText("Ingresa tu usuario o correo").assertExists()
        compose.onNodeWithText("Ingresa tu contraseña").assertExists()
    }

    @Test fun registroMuestraValidacionesYAsignaOperadorPorDefecto() {
        val inventario = StockScanViewModel(InventarioFake())
        val auth = AuthViewModel(CuentasFake())

        compose.setContent {
            MaterialTheme {
                RegistroView(rememberNavController(), inventario, auth)
            }
        }

        compose.onNodeWithText("Datos personales").assertExists()
        compose.onNodeWithText("Nombre completo").assertExists()
        compose.onNodeWithText("Nombre de usuario").assertExists()
        compose.onNodeWithText("Correo electrónico").assertExists()
        compose.onNodeWithText("Perfil inicial").assertExists()
        compose.onNodeWithText(
            "Las cuentas nuevas comienzan como Operador. Los perfiles Bodega, Gerencia y Traslados no se pueden elegir durante el registro."
        ).assertExists()
        compose.onNode(hasText("Crear cuenta") and hasClickAction()).performScrollTo().performClick()
        compose.onNodeWithText("El nombre debe tener al menos 3 caracteres").assertExists()
        compose.onNodeWithText("El usuario debe tener entre 4 y 24 caracteres válidos").assertExists()
        compose.onNodeWithText("Ingresa un correo válido").assertExists()
        compose.onNodeWithText("La contraseña debe tener al menos 8 caracteres").assertExists()
        compose.onNodeWithText("Las contraseñas no coinciden").assertExists()
    }
}
