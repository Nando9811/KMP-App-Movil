
package com.mhealt.app.ui.interventions

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mhealt.app.data.local.preferences.InterventionPreference
import com.mhealt.app.notifications.VisualRestWorkScheduler
import com.mhealt.app.data.local.preferences.VisualRestPreference

private val BackgroundLavender = Color(0xFFFBF8FF)
private val TextPrimary = Color(0xFF292333)
private val TextSecondary = Color(0xFF756D7D)
private val PrimaryPurple = Color(0xFF8063B5)

/**
 * Pantalla de Intervenciones.
 * Permite activar las pausas saludables (y su duración), la respiración
 * guiada y el descanso visual, y probar cada una.
 * Desde 0.14.0 cada cambio se guarda al momento (sin botón "Guardar").
 *
 * @since 0.4.0
 */
@Composable
fun InterventionsScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current

    var showGuidedBreathingDialog by remember {
        mutableStateOf(false)
    }
    var showVisualRestDialog by remember {
        mutableStateOf(false)
    }
    val preference = remember(context) {
        InterventionPreference(context.applicationContext)
    }

    var healthyBreaksEnabled by remember {
        mutableStateOf(preference.isHealthyBreaksEnabled())
    }

    var breakDuration by remember {
        mutableIntStateOf(preference.getBreakDuration())
    }

    var guidedBreathingEnabled by remember {
        mutableStateOf(preference.isGuidedBreathingEnabled())
    }

    var visualRestEnabled by remember {
        mutableStateOf(preference.isVisualRestEnabled())
    }

    // Guardado automático (0.14.0): cada cambio se guarda al momento, sin botón.
    fun persist() {
        val wasVisualRest = preference.isVisualRestEnabled()
        val saved = preference.saveInterventionSettings(
            healthyBreaksEnabled = healthyBreaksEnabled,
            breakDuration = breakDuration,
            guidedBreathingEnabled = guidedBreathingEnabled,
            visualRestEnabled = visualRestEnabled
        )
        if (saved && wasVisualRest != visualRestEnabled) {
            if (visualRestEnabled) {
                // Activar el seguimiento del descanso visual.
                VisualRestWorkScheduler.schedule(context)
            } else {
                // Cancelar los trabajos y limpiar el seguimiento.
                VisualRestWorkScheduler.cancel(context)
                VisualRestPreference.reset(context)
            }
        }
    }

    Scaffold(
        containerColor = BackgroundLavender
    ) { innerPadding ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(BackgroundLavender)
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

            // Encabezado.
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Regresar",
                        tint = TextPrimary
                    )
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Intervenciones saludables",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )

                    Text(
                        text = "Personaliza tus pausas y ejercicios",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
            if (showGuidedBreathingDialog) {
                GuidedBreathingDialog(
                    onDismiss = {
                        showGuidedBreathingDialog = false
                    }
                )
            }
            if (showVisualRestDialog) {
                VisualRestDialog(
                    onDismiss = {
                        showVisualRestDialog = false
                    }
                )
            }

            Text(
                text = "Elige las estrategias que deseas utilizar para acompañar tu bienestar digital. Puedes activar una, varias o continuar sin intervenciones.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )

            // 1. Pausas saludables.
            HealthyBreaksCard(
                enabled = healthyBreaksEnabled,
                onEnabledChange = {
                    healthyBreaksEnabled = it
                    persist()
                },
                breakDuration = breakDuration,
                onDurationChange = {
                    breakDuration = it
                    persist()
                }
            )

            // 2. Respiración guiada.
            InterventionCard(
                title = "Respiración guiada",
                description = "Realiza un ejercicio de respiración consciente de un minuto.",
                icon = Icons.Default.SelfImprovement,
                iconColor = Color(0xFF8063B5),
                iconBackground = Color(0xFFEAE5FA),
                enabled = guidedBreathingEnabled,
                onEnabledChange = {
                    guidedBreathingEnabled = it
                    persist()
                },
                content = {
                    Button(
                        onClick = {
                            showGuidedBreathingDialog = true
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PrimaryPurple
                        )
                    ) {
                        Text("Iniciar ejercicio")
                    }
                }
            )

            // 3. Descanso visual 20-20-20.
            InterventionCard(
                title = "Descanso visual 20-20-20",
                description = "Cada 20 minutos, mira un objeto a unos 6 metros durante 20 segundos.",
                icon = Icons.Default.Visibility,
                iconColor = Color(0xFFD76D99),
                iconBackground = Color(0xFFFCE8F0),
                enabled = visualRestEnabled,
                onEnabledChange = {
                    visualRestEnabled = it
                    persist()
                },
                content = {
                    Button(
                        onClick = {
                            showVisualRestDialog = true
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFD76D99)
                        )
                    ) {
                        Text("Iniciar descanso visual")
                    }
                }
            )
            // Información adicional.
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFFEEE7F8)
                ),
                elevation = CardDefaults.cardElevation(
                    defaultElevation = 0.dp
                )
            ) {
                Text(
                    text = "Puedes continuar utilizando Equilibria sin activar ninguna intervención. Tu monitoreo seguirá funcionando normalmente.",
                    modifier = Modifier.padding(16.dp),
                    color = Color(0xFF51465E),
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "Los cambios se guardan automáticamente.",
                modifier = Modifier.fillMaxWidth(),
                color = TextSecondary,
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

// Tarjeta reutilizable para respiración y descanso visual.
@Composable
private fun InterventionCard(
    title: String,
    description: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconColor: Color,
    iconBackground: Color,
    enabled: Boolean,
    onEnabledChange: (Boolean) -> Unit,
    content: @Composable () -> Unit = {}
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 1.dp
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .background(
                            color = iconBackground,
                            shape = RoundedCornerShape(13.dp)
                        )
                        .padding(11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconColor
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = title,
                        color = TextPrimary,
                        fontWeight = FontWeight.SemiBold,
                        style = MaterialTheme.typography.titleMedium
                    )

                    Text(
                        text = description,
                        color = TextSecondary,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Switch(
                    checked = enabled,
                    onCheckedChange = onEnabledChange
                )
            }

            if (enabled) {
                content()
            }
        }
    }
}
