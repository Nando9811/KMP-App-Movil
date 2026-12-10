package com.mhealt.app.ui.setup

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.FilterChip
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.mhealt.app.R
import com.mhealt.app.domain.model.nmpq.Demographics

/**
 * Pantalla de datos iniciales: nombre, edad, qué estudia, límite diario y
 * sonido de los avisos.
 *
 * Aparece una sola vez, después del consentimiento y del inicio de sesión.
 * Desde Perfil se abre en modo edición ([ProfileSetupUiState.isEditing]),
 * sin el límite diario (ese se cambia en Objetivos y rige desde el día
 * siguiente).
 *
 * @param onBack solo en modo edición: vuelve a Perfil sin guardar.
 * @since 0.13.0
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProfileSetupScreen(
    uiState: ProfileSetupUiState,
    onNameChange: (String) -> Unit,
    onAgeChange: (String) -> Unit,
    onProgramChange: (String) -> Unit,
    onChangeGoal: (Int) -> Unit,
    onSexChange: (String) -> Unit,
    onSave: () -> Unit,
    onBack: (() -> Unit)? = null
) {
    Scaffold(
        topBar = {
            if (uiState.isEditing && onBack != null) {
                TopAppBar(
                    title = { Text("Mis datos") },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                        }
                    }
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (!uiState.isEditing) {
                Header()
            }

            SectionTitle("Sobre ti")
            OutlinedTextField(
                value = uiState.name,
                onValueChange = onNameChange,
                label = { Text("¿Cómo quieres que te llamemos?") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = uiState.ageText,
                onValueChange = onAgeChange,
                label = { Text("Edad (en años)") },
                supportingText = {
                    Text("Equilibria es para personas de ${Demographics.MIN_AGE} a ${Demographics.MAX_AGE} años.")
                },
                isError = uiState.ageText.length == 2 &&
                        uiState.ageText.toInt() !in Demographics.MIN_AGE..Demographics.MAX_AGE,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )
            Text("Sexo", style = MaterialTheme.typography.bodyMedium)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Demographics.SEX_OPTIONS.forEach { option ->
                    FilterChip(
                        selected = uiState.sex == option,
                        onClick = { onSexChange(option) },
                        label = { Text(option) }
                    )
                }
            }
            OutlinedTextField(
                value = uiState.program,
                onValueChange = onProgramChange,
                label = { Text("¿Qué estudias?") },
                placeholder = { Text("Ej.: Diseño gráfico") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth()
            )

            if (!uiState.isEditing) {
                SectionTitle("Tu límite diario")
                GoalPicker(minutes = uiState.goalMinutes, onChange = onChangeGoal)
            }

            uiState.errorMessage?.let {
                Text(text = it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            }

            Button(
                onClick = onSave,
                enabled = uiState.isValid && !uiState.isSaving,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (uiState.isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Text(if (uiState.isEditing) "Guardar cambios" else "Empezar")
                }
            }
        }
    }
}

@Composable
private fun Header() {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Image(
            painter = painterResource(R.drawable.erizo_feliz),
            contentDescription = null,
            modifier = Modifier.size(120.dp)
        )
        Text(
            text = "¡Hola! Cuéntanos un poco de ti",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )
        Text(
            text = "Con estos datos preparamos la app para ti. Puedes cambiarlos luego desde Perfil.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text = text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
}

@Composable
private fun GoalPicker(minutes: Int, onChange: (Int) -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "¿Cuánto tiempo quieres usar el celular como máximo cada día?",
                style = MaterialTheme.typography.bodyMedium
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                FilledTonalIconButton(onClick = { onChange(-30) }, enabled = minutes > 30) {
                    Icon(Icons.Filled.Remove, contentDescription = "Restar 30 minutos")
                }
                Text(
                    text = formatMinutes(minutes),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                FilledTonalIconButton(onClick = { onChange(30) }, enabled = minutes < 1440) {
                    Icon(Icons.Filled.Add, contentDescription = "Sumar 30 minutos")
                }
            }
            Text(
                text = "Este límite rige desde hoy. Si luego lo cambias en Objetivos, " +
                        "el cambio empezará al día siguiente.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// 135 -> "2 h 15 min", 240 -> "4 h", 30 -> "30 min"
private fun formatMinutes(minutes: Int): String {
    val h = minutes / 60
    val m = minutes % 60
    return when {
        h > 0 && m > 0 -> "$h h $m min"
        h > 0 -> "$h h"
        else -> "$m min"
    }
}

@Preview(showBackground = true)
@Composable
private fun ProfileSetupScreenPreview() {
    ProfileSetupScreen(
        uiState = ProfileSetupUiState(isChecking = false, needsSetup = true, name = "Ana", ageText = "21"),
        onNameChange = {}, onAgeChange = {}, onProgramChange = {}, onChangeGoal = {},
        onSexChange = {}, onSave = {}
    )
}
