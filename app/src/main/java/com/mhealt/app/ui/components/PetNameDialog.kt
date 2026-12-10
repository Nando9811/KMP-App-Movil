package com.mhealt.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mhealt.app.domain.model.UserProfile
import com.mhealt.app.domain.model.pet.PetType

/**
 * Ventana para ponerle o cambiarle el nombre a la mascota.
 * Se abre sola al ganar la insignia "Primer paso" y después desde Progreso → Mascota o Perfil.
 * Solo deja escribir letras y espacios, hasta 15 caracteres.
 *
 * @since 0.8.0
 */
@Composable
fun PetNameDialog(
    currentName: String,
    unlockedNow: Boolean,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    // Si todavía tiene el nombre por defecto, el campo empieza vacío.
    var name by remember {
        mutableStateOf(if (PetType.entries.any { it.defaultName == currentName }) "" else currentName)
    }

    val maxLength = UserProfile.PET_NAME_MAX_LENGTH
    val canSave = name.trim().length >= UserProfile.PET_NAME_MIN_LENGTH && !isSaving

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        title = {
            Text(
                if (unlockedNow) "🏅 ¡Desbloqueaste el nombre de tu mascota!"
                else "Nombre de tu mascota"
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = if (unlockedNow) {
                        "Ganaste la insignia Primer paso. ¿Cómo quieres llamarlo?"
                    } else {
                        "Puedes cambiarle el nombre cuando quieras."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { input ->
                        // Solo letras y espacios, hasta el máximo permitido.
                        val filtered = input.filter { it.isLetter() || it == ' ' }
                        if (filtered.length <= maxLength) name = filtered
                    },
                    label = { Text("Nombre") },
                    placeholder = { Text("Ej.: Luna") },
                    singleLine = true,
                    enabled = !isSaving,
                    supportingText = { Text("${name.length} / $maxLength") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(name) }, enabled = canSave) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Text("Guardar")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSaving) {
                Text(if (unlockedNow) "Más tarde" else "Cancelar")
            }
        }
    )
}