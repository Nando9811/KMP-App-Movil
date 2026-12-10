
package com.mhealt.app.ui.interventions

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mhealt.app.data.local.preferences.RelaxSoundPreference
import com.mhealt.app.data.repository.AuthRepositoryImpl
import com.mhealt.app.data.repository.ProgressRepositoryImpl
import com.mhealt.app.domain.model.DailyProgress
import com.mhealt.app.domain.model.TaskCompletionResult
import com.mhealt.app.domain.usecase.GetCurrentUserUseCase
import com.mhealt.app.domain.usecase.RegisterBreathingUseCase
import com.mhealt.app.ui.components.RelaxSoundEffect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.time.LocalDate
import java.util.UUID

/**
 * Ejercicio de respiración guiada por ciclos
 * (inhalar, sostener y exhalar) con cuenta regresiva.
 *
 * Desde 0.14.0 suena de fondo un sonido continuo de relajación (mar, pájaros, quebrada, viento
 * o jazz) que se elige en Ajustes de la app, igual que si empieza con sonido o en silencio
 * ([RelaxSoundPreference]). Se puede silenciar o activar durante el ejercicio. Al terminar
 * se registra el ejercicio: el primero del día suma [DailyProgress.BREATHING_POINTS] puntos.
 *
 * @since 0.4.0
 */
@Composable
fun GuidedBreathingDialog(
    onDismiss: () -> Unit
) {
    var currentCycle by remember { mutableIntStateOf(1) }
    var currentPhase by remember { mutableStateOf("Prepárate") }
    var secondsRemaining by remember { mutableIntStateOf(3) }
    var isRunning by remember { mutableStateOf(true) }
    var isCompleted by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val relax = remember { RelaxSoundPreference.current(context) }
    var soundOn by remember { mutableStateOf(relax.breathingOn) }
    var resultMessage by remember { mutableStateOf<String?>(null) }
    val sessionId = remember { UUID.randomUUID().toString() }

    // Sonido continuo de relajación mientras dura el ejercicio (0.14.0).
    RelaxSoundEffect(
        sound = relax.breathingSound,
        volumePercent = relax.volume,
        playing = soundOn && isRunning
    )

    val targetScale = when (currentPhase) {
        "Inhala" -> 1.35f
        "Retén suavemente" -> 1.35f
        "Exhala" -> 0.85f
        else -> 1f
    }

    val circleScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = tween(durationMillis = 1000),
        label = "breathingCircle"
    )

    LaunchedEffect(isRunning) {
        if (isRunning) {
            // Preparación inicial.
            currentPhase = "Prepárate"
            secondsRemaining = 3

            repeat(3) {
                delay(1000)
                secondsRemaining--
            }

            val phases = listOf(
                "Inhala" to 4,
                "Retén suavemente" to 2,
                "Exhala" to 6
            )

            // Cinco ciclos de respiración: 60 segundos.
            for (cycle in 1..5) {
                currentCycle = cycle

                for ((phase, duration) in phases) {
                    currentPhase = phase
                    secondsRemaining = duration

                    repeat(duration) {
                        delay(1000)
                        secondsRemaining--
                    }
                }
            }

            isCompleted = true
            isRunning = false
            resultMessage = "Guardando…"
            resultMessage = registerCompletedBreathing(sessionId)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isCompleted) {
                    "¡Ejercicio completado!"
                } else {
                    "Respiración guiada"
                },
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                if (isCompleted) {
                    Text(
                        text = "¡Excelente trabajo!",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "Has completado los cinco ciclos de respiración. Tómate un momento antes de continuar."
                    )

                    resultMessage?.let { message ->
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = message,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Sigue el ritmo del círculo y respira con tranquilidad.",
                            fontSize = 14.sp,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { soundOn = !soundOn }) {
                            Icon(
                                imageVector = if (soundOn) Icons.AutoMirrored.Filled.VolumeUp
                                else Icons.AutoMirrored.Filled.VolumeOff,
                                contentDescription = if (soundOn) "Silenciar ${relax.breathingSound.label.lowercase()}"
                                else "Activar sonido: ${relax.breathingSound.label.lowercase()}"
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    Box(
                        modifier = Modifier
                            .size(150.dp)
                            .scale(circleScale)
                            .background(
                                color = Color(0xFF8B70C5).copy(alpha = 0.18f),
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(100.dp)
                                .background(
                                    color = Color(0xFF8B70C5),
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = secondsRemaining.toString(),
                                color = Color.White,
                                fontSize = 32.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    Text(
                        text = currentPhase,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Ciclo $currentCycle de 5",
                        fontSize = 14.sp
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "Inhala 4 s · Retén 2 s · Exhala 6 s\n" +
                            "La primera del día suma ${DailyProgress.BREATHING_POINTS} pts",
                        textAlign = TextAlign.Center,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text(if (isCompleted) "Finalizar" else "Cancelar")
            }
        }
    )
}

private const val BREATHING_SAVE_TIMEOUT_MILLIS = 15_000L

// Guarda la respiración completada y devuelve el mensaje para el usuario.
private suspend fun registerCompletedBreathing(sessionId: String): String {
    val user = GetCurrentUserUseCase(AuthRepositoryImpl())()
        ?: return "Inicia sesión para sumar puntos con tus respiraciones."

    val result = withTimeoutOrNull(BREATHING_SAVE_TIMEOUT_MILLIS) {
        withContext(Dispatchers.IO) {
            RegisterBreathingUseCase(ProgressRepositoryImpl())(
                uid = user.uid,
                date = LocalDate.now().toString(),
                sessionId = sessionId
            )
        }
    } ?: return "No se pudo guardar el ejercicio. Inténtalo de nuevo."

    return when (result) {
        is TaskCompletionResult.Completed -> when {
            result.pauseLimitReached -> "Ejercicio registrado. Los puntos son para la primera respiración del día."
            result.awardedPoints == 0 -> "Ejercicio registrado. Ya llegaste a los ${DailyProgress.MAX_DAILY_POINTS} puntos de hoy."
            else -> "+${result.awardedPoints} pts para tu progreso"
        }
        TaskCompletionResult.AlreadyDone -> "Ejercicio registrado."
        is TaskCompletionResult.Error -> "No se pudo guardar el ejercicio. Inténtalo de nuevo."
    }
}
