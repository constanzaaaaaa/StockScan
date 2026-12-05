package com.example.stockscan.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** Estado visual accesible; el mensaje pertenece a las reglas de dominio. */
@Composable
fun IconoValidacion(error: String?, valido: Boolean = false) {
    if (error != null || valido) {
        val descripcion = if (error != null) "Campo inválido" else "Campo válido"
        Text(
            if (error != null) "⚠" else "✓",
            color = if (error != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
            modifier = Modifier.semantics { contentDescription = descripcion }
        )
    }
}

@Composable
fun ErrorCampo(error: String?) {
    AnimatedVisibility(visible = error != null) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically) {
            IconoValidacion(error)
            Text(error.orEmpty(), color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall)
        }
    }
}
