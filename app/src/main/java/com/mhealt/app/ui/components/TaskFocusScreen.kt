package com.mhealt.app.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.mhealt.app.data.local.preferences.FeedbackPreference
import com.mhealt.app.data.local.preferences.RelaxSound
import com.mhealt.app.domain.model.ActivityTask
import com.mhealt.app.notifications.AppFeedback
import com.mhealt.app.notifications.FocusMode
import com.mhealt.app.notifications.NotificationHelper
import kotlinx.coroutines.delay
import java.util.Locale

private val FocusBg = Color(0xFF1E1B2E)
private val FocusText = Color(0xFFF4F1FA)
private val FocusMuted = Color(0xFFB9B3CC)

/**
 * Pantalla completa mientras se hace una tarea del día (0.13.0).
 *
 * Es [FocusSessionScreen] con los textos de la tarea; al terminar la tarea se marca con
 * "Marcar como realizada".
 *
 * @param task tarea en curso.
 * @param endsAtElapsed momento en que termina, en `SystemClock.elapsedRealtime()`.
 * @param note nota de la tarea (solo si pide escribir).
 * @param onNoteChange cambia la nota.
 * @param onCancel cancela la tarea.
 * @param onFinish la marca como realizada (solo cuando se acabó el tiempo).
 * @since 0.13.0
 */
@Composable
fun TaskFocusScreen(
    task: ActivityTask,
    endsAtElapsed: Long,
    note: String,
    onNoteChange: (String) -> Unit,
    onCancel: () -> Unit,
    onFinish: () -> Unit
) {
    val style = taskIconOf(task)
    FocusSessionScreen(
        title = task.title,
        instruction = task.instruction,
        icon = style.icon,
        accent = style.color,
        totalMillis = task.durationMinutes * 60_000L,
        endsAtElapsed = endsAtElapsed,
        stayMessage = "Quédate aquí hasta que termine el tiempo. Si sales, la tarea no suma puntos.",
        cancelLabel = "Cancelar tarea",
        cancelQuestion = "¿Cancelar la tarea?",
        cancelExplanation = "Si sales ahora no sumarás los puntos. Puedes volver a empezarla cuando quieras.",
        finishLabel = "Marcar como realizada (+${task.points} pts)",
        onCancel = onCancel,
        onFinish = onFinish
    ) {
        if (task.requiresWriting) {
            OutlinedTextField(
                value = note,
                onValueChange = onNoteChange,
                label = { Text("Tu nota (solo queda en tu celular)") },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 110.dp),
                colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                    focusedTextColor = FocusText,
                    unfocusedTextColor = FocusText,
                    focusedLabelColor = FocusMuted,
                    unfocusedLabelColor = FocusMuted,
                    focusedBorderColor = style.color,
                    unfocusedBorderColor = FocusMuted.copy(alpha = 0.5f),
                    cursorColor = style.color
                )
            )
        }
    }
}

/**
 * Pantalla completa con cuenta regresiva para tareas, pausas saludables y descansos visuales (0.13.0).
 *
 * No se puede cerrar con "atrás" hasta que se acaba el tiempo, salvo cancelando. Al terminar
 * suena y vibra con los ajustes del usuario y muestra el botón [finishLabel].
 *
 * Mientras corre el tiempo:
 * - la pantalla no se apaga;
 * - si el usuario activó el modo concentración, el celular solo deja pasar llamadas ([FocusMode]);
 * - si activó "Fijar la pantalla", Android fija la app (para salir hay que cancelar o mantener
 *   pulsados Atrás y Recientes, según el celular).
 *
 * El tiempo se cuenta con el reloj del sistema, así que sigue corriendo aunque se gire la
 * pantalla o se salga un momento de la app.
 *
 * @param title título de la actividad.
 * @param instruction qué hacer mientras corre el tiempo.
 * @param icon ícono de la actividad.
 * @param accent color de la actividad.
 * @param totalMillis duración total, para la barra circular.
 * @param endsAtElapsed momento en que termina, en `SystemClock.elapsedRealtime()`.
 * @param stayMessage aviso de que hay que quedarse hasta el final.
 * @param cancelLabel texto del botón para cancelar.
 * @param cancelQuestion título del diálogo que confirma la cancelación.
 * @param cancelExplanation qué pasa si se cancela.
 * @param finishLabel texto del botón final.
 * @param onCancel se cancela antes de tiempo.
 * @param onFinish se pulsa el botón final (solo cuando se acabó el tiempo).
 * @param onTimeUp se acabó el tiempo (se llama una vez).
 * @param finishedMessage texto bajo el reloj cuando terminó (por ejemplo, los puntos ganados).
 * @param showSeconds `true` para mostrar solo los segundos (descansos cortos).
 * @param ambientSound sonido de relajación de fondo, o `null` si la actividad no tiene; arriba
 *   aparece un botón para activarlo o silenciarlo mientras dura (0.14.0).
 * @param ambientVolume volumen del sonido de fondo, de 0 a 100.
 * @param ambientStartsOn `true` si el sonido empieza activado.
 * @param extraContent contenido bajo el reloj (por ejemplo, la nota de una tarea).
 * @since 0.13.0
 */
@Composable
fun FocusSessionScreen(
    title: String,
    instruction: String,
    icon: ImageVector,
    accent: Color,
    totalMillis: Long,
    endsAtElapsed: Long,
    stayMessage: String,
    cancelLabel: String,
    cancelQuestion: String,
    cancelExplanation: String,
    finishLabel: String,
    onCancel: () -> Unit,
    onFinish: () -> Unit,
    onTimeUp: () -> Unit = {},
    finishedMessage: String? = null,
    showSeconds: Boolean = false,
    ambientSound: RelaxSound? = null,
    ambientVolume: Int = 60,
    ambientStartsOn: Boolean = true,
    extraContent: @Composable () -> Unit = {}
) {
    val context = LocalContext.current
    val view = LocalView.current
    var ambientOn by rememberSaveable { mutableStateOf(ambientStartsOn) }
    var now by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    var confirmCancel by rememberSaveable { mutableStateOf(false) }
    val remainingMillis = (endsAtElapsed - now).coerceAtLeast(0)
    val finished = remainingMillis == 0L
    var alerted by rememberSaveable { mutableStateOf(false) }

    // Sonido de relajación de fondo mientras corre el tiempo (0.14.0).
    if (ambientSound != null) {
        RelaxSoundEffect(sound = ambientSound, volumePercent = ambientVolume, playing = ambientOn && !finished)
    }

    // Pantalla encendida, modo concentración y pantalla fijada mientras dura.
    DisposableEffect(Unit) {
        view.keepScreenOn = true
        val activity = context.findActivity()
        if (SystemClock.elapsedRealtime() < endsAtElapsed) {
            val minutesLeft = ((endsAtElapsed - SystemClock.elapsedRealtime()) / 60_000L).toInt() + 1
            FocusMode.start(context, minutesLeft)
            if (FeedbackPreference.current(context).focusPin) {
                runCatching { activity?.startLockTask() }
            }
        }
        onDispose {
            view.keepScreenOn = false
            FocusMode.stop(context)
            runCatching { activity?.stopLockTask() }
        }
    }

    LaunchedEffect(finished) {
        while (!finished) {
            delay(250)
            now = SystemClock.elapsedRealtime()
            if (now >= endsAtElapsed) break
        }
        if (now >= endsAtElapsed && !alerted) {
            alerted = true
            FocusMode.stop(context)
            runCatching { context.findActivity()?.stopLockTask() }
            AppFeedback.vibrateOnly(context)
            AppFeedback.playSound(
                context,
                NotificationHelper.currentSound(context),
                FeedbackPreference.current(context).soundVolume
            )
            onTimeUp()
        }
    }

    Dialog(
        onDismissRequest = { if (finished) onFinish() else confirmCancel = true },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(FocusBg)
                .systemBarsPadding()
        ) {
            if (ambientSound != null && !finished) {
                IconButton(
                    onClick = { ambientOn = !ambientOn },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                ) {
                    Icon(
                        imageVector = if (ambientOn) Icons.AutoMirrored.Filled.VolumeUp
                        else Icons.AutoMirrored.Filled.VolumeOff,
                        contentDescription = if (ambientOn) "Silenciar ${ambientSound.label.lowercase()}"
                        else "Activar sonido: ${ambientSound.label.lowercase()}",
                        tint = FocusMuted
                    )
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Spacer(Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .background(accent.copy(alpha = 0.22f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(38.dp))
                }
                Text(
                    text = title,
                    color = FocusText,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = instruction,
                    color = FocusMuted,
                    fontSize = 15.sp,
                    textAlign = TextAlign.Center
                )

                val total = totalMillis.coerceAtLeast(1L)
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
                    CircularProgressIndicator(
                        progress = { 1f - remainingMillis.toFloat() / total },
                        modifier = Modifier.size(220.dp),
                        strokeWidth = 10.dp,
                        color = accent,
                        trackColor = FocusText.copy(alpha = 0.12f)
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = when {
                                finished -> "¡Listo!"
                                showSeconds -> "${(remainingMillis + 999) / 1000}"
                                else -> formatTime(remainingMillis)
                            },
                            color = FocusText,
                            fontSize = 48.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = when {
                                finished -> "Tiempo cumplido"
                                showSeconds -> "Segundos restantes"
                                else -> "Tiempo restante"
                            },
                            color = FocusMuted,
                            fontSize = 13.sp
                        )
                    }
                }

                extraContent()

                if (finished && finishedMessage != null) {
                    Text(
                        text = finishedMessage,
                        color = FocusText,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )
                }

                if (!finished) {
                    Text(
                        text = stayMessage,
                        color = FocusMuted,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(Modifier.weight(1f, fill = false))

                if (finished) {
                    Button(
                        onClick = onFinish,
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = accent)
                    ) {
                        Text(finishLabel, fontWeight = FontWeight.SemiBold)
                    }
                } else {
                    TextButton(onClick = { confirmCancel = true }) {
                        Text(cancelLabel, color = FocusMuted)
                    }
                }
            }
        }

        if (confirmCancel && !finished) {
            AlertDialog(
                onDismissRequest = { confirmCancel = false },
                title = { Text(cancelQuestion) },
                text = { Text(cancelExplanation) },
                confirmButton = {
                    TextButton(onClick = { confirmCancel = false; onCancel() }) {
                        Text(cancelLabel, color = MaterialTheme.colorScheme.error)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { confirmCancel = false }) { Text("Seguir") }
                }
            )
        }
    }
}

private fun formatTime(millis: Long): String {
    val totalSeconds = (millis + 999) / 1000
    return String.format(Locale.ROOT, "%02d:%02d", totalSeconds / 60, totalSeconds % 60)
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
