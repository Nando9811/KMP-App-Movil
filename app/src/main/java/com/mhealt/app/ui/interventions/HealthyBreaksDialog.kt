package com.mhealt.app.ui.interventions

import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mhealt.app.data.repository.AuthRepositoryImpl
import com.mhealt.app.data.repository.ProgressRepositoryImpl
import com.mhealt.app.domain.model.DailyProgress
import com.mhealt.app.domain.model.TaskCompletionResult
import com.mhealt.app.domain.usecase.GetCurrentUserUseCase
import com.mhealt.app.domain.usecase.RegisterPauseUseCase
import com.mhealt.app.ui.components.FocusSessionScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.time.LocalDate
import java.util.UUID

private val BreakTextPrimary = Color(0xFF292333)
private val BreakTextSecondary = Color(0xFF756D7D)
private val BreakPrimaryPurple = Color(0xFF8063B5)
private val BreakGreen = Color(0xFF3FBF9B)

// Tiempo máximo para guardar la pausa antes de avisar que no se pudo.
private const val SAVE_TIMEOUT_MILLIS = 15_000L

/**
 * Pausa saludable con temporizador.
 * Desde 0.13.0 corre en pantalla completa como las tareas ([FocusSessionScreen]): no se puede
 * salir sin cancelar y, según los ajustes, la app se fija y el celular solo deja pasar llamadas.
 * Al completarla la registra en la base de datos local y suma puntos
 * (solo las 3 primeras pausas del día).
 *
 * @since 0.4.0
 */
@Composable
fun HealthyBreaksCard(
    enabled: Boolean,
    onEnabledChange: (Boolean) -> Unit,
    breakDuration: Int,
    onDurationChange: (Int) -> Unit
) {
    // El guardado corre en su propio scope para que cerrar la pantalla no lo cancele.
    val scope = rememberCoroutineScope()

    // Pausa en curso en pantalla completa (0.13.0): su id, su duración y cuándo termina.
    // Se guardan para que la pausa siga aunque se gire la pantalla.
    var pauseId by rememberSaveable { mutableStateOf<String?>(null) }
    var pauseMinutes by rememberSaveable { mutableIntStateOf(0) }
    var pauseEndsAt by rememberSaveable { mutableLongStateOf(0L) }
    // Cada pausa se registra una sola vez (0.13.0).
    var registeredPauseId by rememberSaveable { mutableStateOf<String?>(null) }

    // Mensaje de puntos al terminar la pausa.
    var rewardMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var savingPause by remember { mutableStateOf(false) }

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
                            color = Color(0xFFDDF3EB),
                            shape = RoundedCornerShape(13.dp)
                        )
                        .padding(11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Favorite,
                        contentDescription = null,
                        tint = Color(0xFF27977C)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Pausas saludables",
                        color = BreakTextPrimary,
                        fontWeight = FontWeight.SemiBold,
                        style = MaterialTheme.typography.titleMedium
                    )

                    Text(
                        text = "Tómate un descanso durante el uso del smartphone. " +
                                "Las ${DailyProgress.MAX_PAID_PAUSES} primeras pausas del día suman puntos: " +
                                "1 pt (1 y 3 min), 3 pts (5 min) o 5 pts (10 min).",
                        color = BreakTextSecondary,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Switch(
                    checked = enabled,
                    onCheckedChange = onEnabledChange
                )
            }

            if (enabled) {
                Text(
                    text = "Duración de la pausa",
                    color = BreakTextPrimary,
                    fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.bodyMedium
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(1, 3, 5, 10).forEach { minutes ->
                        FilterChip(
                            selected = breakDuration == minutes,
                            onClick = {
                                onDurationChange(minutes)
                            },
                            label = {
                                Text("$minutes min")
                            }
                        )
                    }
                }

                Button(
                    onClick = {
                        rewardMessage = null
                        pauseMinutes = breakDuration
                        pauseEndsAt = SystemClock.elapsedRealtime() + breakDuration * 60_000L
                        pauseId = UUID.randomUUID().toString()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BreakPrimaryPurple
                    )
                ) {
                    Text(
                        text = "Iniciar pausa",
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }

    // Pausa en pantalla completa, fijada como las tareas (0.13.0).
    val activePause = pauseId
    if (activePause != null) {
        FocusSessionScreen(
            title = "Pausa saludable",
            instruction = "Este es tu momento para descansar. Aléjate un poco de la pantalla, " +
                    "estírate o respira profundo.",
            icon = Icons.Default.Favorite,
            accent = BreakGreen,
            totalMillis = pauseMinutes * 60_000L,
            endsAtElapsed = pauseEndsAt,
            stayMessage = "Quédate aquí hasta que termine la pausa. Si sales, no suma puntos.",
            cancelLabel = "Cancelar pausa",
            cancelQuestion = "¿Cancelar la pausa?",
            cancelExplanation = "Si sales ahora la pausa no se registra ni suma puntos.",
            finishLabel = "Finalizar",
            finishedMessage = if (savingPause) "Guardando tus puntos…" else
                "Completaste tu pausa de $pauseMinutes min. ${rewardMessage.orEmpty()}".trim(),
            onTimeUp = {
                // La pausa terminó completa: se registra y se muestran los puntos.
                if (activePause != registeredPauseId) {
                    registeredPauseId = activePause
                    savingPause = true
                    val minutes = pauseMinutes
                    scope.launch {
                        try {
                            rewardMessage = registerCompletedPause(minutes, activePause)
                        } finally {
                            savingPause = false
                        }
                    }
                }
            },
            onCancel = { pauseId = null },
            onFinish = { pauseId = null }
        )
    }
}

// Guarda la pausa completada y devuelve el mensaje para el usuario.
private suspend fun registerCompletedPause(durationMinutes: Int, pauseId: String): String {
    val user = GetCurrentUserUseCase(AuthRepositoryImpl())()
        ?: return "Inicia sesión para sumar puntos con tus pausas."

    val result = withTimeoutOrNull(SAVE_TIMEOUT_MILLIS) {
        withContext(Dispatchers.IO) {
            RegisterPauseUseCase(ProgressRepositoryImpl())(
                uid = user.uid,
                date = LocalDate.now().toString(),
                durationMinutes = durationMinutes,
                pauseId = pauseId
            )
        }
    } ?: return "No se pudo guardar la pausa. Inténtalo de nuevo."

    return when (result) {
        is TaskCompletionResult.Completed -> when {
            result.pauseLimitReached ->
                "Pausa registrada. Los puntos son para las ${DailyProgress.MAX_PAID_PAUSES} primeras pausas del día."
            result.awardedPoints == 0 ->
                "Pausa registrada. Ya llegaste a los ${DailyProgress.MAX_DAILY_POINTS} puntos de hoy."
            else -> "+${result.awardedPoints} pts para tu progreso"
        }
        TaskCompletionResult.AlreadyDone -> "Pausa registrada."
        is TaskCompletionResult.Error -> "No se pudo guardar la pausa. Inténtalo de nuevo."
    }
}