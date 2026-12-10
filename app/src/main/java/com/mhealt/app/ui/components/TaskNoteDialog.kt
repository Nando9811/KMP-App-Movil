package com.mhealt.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import com.mhealt.app.data.local.TaskNoteStore
import com.mhealt.app.domain.model.ActivityTask

/**
 * Ventana para escribir la nota de una tarea que pide anotar algo.
 * La nota se guarda solo en el celular. Escribir es opcional: también se puede
 * hacer en papel y marcar la tarea como realizada sin nota.
 *
 * @since 0.10.0
 */
@Composable
fun TaskNoteDialog(
    task: ActivityTask,
    initialText: String,
    isDone: Boolean,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
    onSaveAndComplete: (String) -> Unit
) {
    var text by remember { mutableStateOf(initialText) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(task.title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = task.instruction,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = text,
                    onValueChange = { if (it.length <= TaskNoteStore.MAX_LENGTH) text = it },
                    label = { Text("Mi nota") },
                    supportingText = {
                        Text("🔒 Solo se guarda en tu celular · ${text.length} / ${TaskNoteStore.MAX_LENGTH}")
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 140.dp)
                )
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = { onSave(text) }) { Text("Guardar") }
                if (!isDone) {
                    Button(onClick = { onSaveAndComplete(text) }) { Text("Guardar y empezar") }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}