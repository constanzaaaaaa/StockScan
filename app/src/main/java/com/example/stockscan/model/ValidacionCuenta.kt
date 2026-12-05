package com.example.stockscan.model

/** Reglas compartidas por formularios Compose y AuthViewModel; no dependen de Android. */
object ValidacionCuenta {
    fun identificador(valor: String): String? =
        if (valor.isBlank()) "Ingresa tu usuario o correo" else null
    fun claveAcceso(valor: String): String? =
        if (valor.isBlank()) "Ingresa tu contraseña" else null
    fun nombre(valor: String): String? =
        if (valor.trim().length < 3) "El nombre debe tener al menos 3 caracteres" else null
    fun usuario(valor: String): String? =
        if (!valor.matches(Regex("[A-Za-z0-9._-]{4,24}"))) "El usuario debe tener entre 4 y 24 caracteres válidos" else null
    fun correo(valor: String): String? =
        if (!valor.matches(Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$"))) "Ingresa un correo válido" else null
    fun clave(valor: String): String? =
        if (valor.length < 8) "La contraseña debe tener al menos 8 caracteres" else null
    fun codigo(valor: String): String? =
        if (!valor.matches(Regex("[0-9]{6}"))) "El código debe tener 6 dígitos" else null
    fun nuevaClave(valor: String): String? =
        if (valor.length < 8) "La nueva contraseña debe tener al menos 8 caracteres" else null
    fun confirmacion(clave: String, confirmar: String): String? =
        if (clave != confirmar || confirmar.isBlank()) "Las contraseñas no coinciden" else null
    fun cambioSolicitado(actual: String, nueva: String, confirmar: String): Boolean =
        actual.isNotEmpty() || nueva.isNotEmpty() || confirmar.isNotEmpty()
    fun claveActual(actual: String): String? =
        if (actual.isBlank()) "Ingresa tu contraseña actual" else null
}
