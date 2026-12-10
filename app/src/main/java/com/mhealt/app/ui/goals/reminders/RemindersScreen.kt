
package com.mhealt.app.ui.goals.reminders

import androidx.compose.material3.TextButton
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Add
import java.util.Locale
import com.mhealt.app.data.local.preferences.ReminderTime
import androidx.compose.runtime.mutableStateListOf
import android.app.TimePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mhealt.app.notifications.DailyReminderScheduler
import com.mhealt.app.data.local.preferences.ReminderPreference

private val BackgroundLavender = Color(0xFFFBF8FF)
private val TextPrimary = Color(0xFF292333)
private val TextSecondary = Color(0xFF756D7D)
private val PrimaryGreen = Color(0xFF299C7C)
private val SoftPink = Color(0xFFFCE8F0)

// Hora en formato de 12 horas, por ejemplo "08:00 a. m.".
private fun formatTime12(time: ReminderTime): String = String.format(
    Locale.getDefault(),
    "%02d:%02d %s",
    if (time.hour % 12 == 0) 12 else time.hour % 12,
    time.minute,
    if (time.hour < 12) "a. m." else "p. m."
)

/**
 * Permite configurar y guardar los recordatorios diarios
 * de MHealt (hasta 3 horas desde 0.13.0) y programa o cancela las notificaciones automáticamente.
 * Desde 0.14.0 cada cambio se guarda al momento (sin botón "Guardar").
 *
 * @since 0.4.0
 */
@Composable
fun RemindersScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current

    val applicationContext = context.applicationContext

    val reminderPreference = remember(context) {
        ReminderPreference(applicationContext)
    }

    // Recuperar la configuración almacenada.
    var reminderEnabled by remember {
        mutableStateOf(reminderPreference.isReminderEnabled())
    }

    // Horas de los recordatorios (hasta 3, 0.13.0).
    val times = remember {
        mutableStateListOf<ReminderTime>().apply { addAll(reminderPreference.getReminderTimes()) }
    }

    // Guardado automático (0.14.0): guarda y vuelve a programar los avisos tras cada cambio.
    fun persist() {
        val saved = reminderPreference.saveReminderSettings(
            enabled = reminderEnabled,
            times = times.toList()
        )
        if (saved) {
            if (reminderEnabled) {
                DailyReminderScheduler.schedule(applicationContext)
            } else {
                DailyReminderScheduler.cancel(applicationContext)
            }
        }
    }

    // Abre el selector de hora; onPicked recibe la hora elegida.
    fun pickTime(initial: ReminderTime, onPicked: (ReminderTime) -> Unit) {
        TimePickerDialog(
            context,
            { _, hour, minute -> onPicked(ReminderTime(hour, minute)) },
            initial.hour,
            initial.minute,
            false
        ).show()
    }

    Scaffold(
        containerColor = BackgroundLavender
    ) { innerPadding ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(BackgroundLavender)
                .padding(innerPadding)
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {

            // Encabezado.
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.Default.ArrowBack,
                        contentDescription = "Volver",
                        tint = TextPrimary
                    )
                }

                Text(
                    text = "Recordatorios",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            }

            Text(
                text = "Configura hasta 3 avisos al día para recordar tus tareas pendientes.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )

            // Activación del recordatorio.
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color.White
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Notifications,
                        contentDescription = null,
                        tint = Color(0xFFD76D99),
                        modifier = Modifier.size(28.dp)
                    )

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Activar recordatorios",
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary
                        )

                        Text(
                            text = if (reminderEnabled) {
                                "Recibirás un aviso todos los días"
                            } else {
                                "Recordatorios desactivados"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }

                    Switch(
                        checked = reminderEnabled,
                        onCheckedChange = {
                            reminderEnabled = it
                            persist()
                        }
                    )
                }
            }

            // Horas de los recordatorios.
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color.White
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Horas de los recordatorios · ${times.size} de ${ReminderPreference.MAX_REMINDERS}",
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary
                    )

                    times.sortedBy { it.minuteOfDay }.forEach { time ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = reminderEnabled) {
                                    pickTime(time) { picked ->
                                        val index = times.indexOf(time)
                                        if (index >= 0 && picked !in times) {
                                            times[index] = picked
                                            persist()
                                        }
                                    }
                                },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AccessTime,
                                contentDescription = null,
                                tint = PrimaryGreen,
                                modifier = Modifier.size(26.dp)
                            )
                            Text(
                                text = formatTime12(time),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (reminderEnabled) PrimaryGreen else TextSecondary,
                                modifier = Modifier.weight(1f)
                            )
                            if (times.size > 1) {
                                IconButton(
                                    onClick = {
                                        times.remove(time)
                                        persist()
                                    },
                                    enabled = reminderEnabled
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Quitar recordatorio de las ${formatTime12(time)}",
                                        tint = TextSecondary
                                    )
                                }
                            }
                        }
                    }

                    if (times.size < ReminderPreference.MAX_REMINDERS) {
                        TextButton(
                            enabled = reminderEnabled,
                            onClick = {
                                val last = times.maxByOrNull { it.minuteOfDay } ?: ReminderTime(8, 0)
                                pickTime(ReminderTime((last.hour + 4) % 24, last.minute)) { picked ->
                                    if (picked !in times && times.size < ReminderPreference.MAX_REMINDERS) {
                                        times.add(picked)
                                        persist()
                                    }
                                }
                            }
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(Modifier.size(6.dp))
                            Text("Agregar recordatorio")
                        }
                    }

                    Text(
                        text = if (reminderEnabled) {
                            "Toca una hora para cambiarla. Puedes tener hasta ${ReminderPreference.MAX_REMINDERS} al día."
                        } else {
                            "Activa los recordatorios para configurar las horas"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            // Información de periodicidad.
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = SoftPink
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Recordatorio diario",
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary
                    )

                    Text(
                        text = "Recibirás una notificación a cada hora elegida para revisar tus tareas pendientes.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            Text(
                text = "Los cambios se guardan automáticamente.",
                modifier = Modifier.fillMaxWidth(),
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )
        }
    }
}
