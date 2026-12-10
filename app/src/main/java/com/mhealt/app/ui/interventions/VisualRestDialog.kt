package com.mhealt.app.ui.interventions

import android.os.SystemClock
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.mhealt.app.data.local.preferences.RelaxSoundPreference
import com.mhealt.app.data.local.preferences.VisualRestPreference
import com.mhealt.app.monitoring.service.UsageStatsService
import com.mhealt.app.ui.components.FocusSessionScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// Duración del descanso visual (regla 20-20-20).
private const val VISUAL_REST_MILLIS = 20_000L

/**
 * Descanso visual de 20 segundos (regla 20-20-20).
 * Al terminar reinicia el conteo de 20 minutos de uso.
 *
 * Desde 0.13.0 corre en pantalla completa como las tareas ([FocusSessionScreen]): no se puede
 * salir sin cancelar y, según los ajustes, la app se fija y el celular solo deja pasar llamadas.
 * Desde 0.14.0 suena de fondo el sonido de relajación elegido en Ajustes, que se puede silenciar.
 *
 * @param onDismiss se cierra (al cancelar o al terminar).
 * @since 0.4.0
 */
@Composable
fun VisualRestDialog(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    // Sonido de relajación elegido en Ajustes de la app (0.14.0).
    val relax = remember { RelaxSoundPreference.current(context) }
    // Se guarda para que el tiempo siga aunque se gire la pantalla.
    var endsAt by rememberSaveable { mutableLongStateOf(0L) }
    if (endsAt == 0L) endsAt = SystemClock.elapsedRealtime() + VISUAL_REST_MILLIS

    FocusSessionScreen(
        title = "Descanso visual 20-20-20",
        instruction = "Mira un objeto que esté a unos 6 metros de distancia. " +
                "Relaja la vista y evita mirar la pantalla.",
        icon = Icons.Default.Visibility,
        accent = Color(0xFFD76D99),
        totalMillis = VISUAL_REST_MILLIS,
        endsAtElapsed = endsAt,
        stayMessage = "Quédate aquí hasta que terminen los 20 segundos.",
        cancelLabel = "Cancelar descanso",
        cancelQuestion = "¿Cancelar el descanso visual?",
        cancelExplanation = "Si sales ahora el descanso no se cuenta y el aviso volverá más tarde.",
        finishLabel = "Finalizar",
        finishedMessage = "¡Excelente! Completaste tus 20 segundos de descanso visual.",
        showSeconds = true,
        ambientSound = relax.visualRestSound,
        ambientVolume = relax.volume,
        ambientStartsOn = relax.visualRestOn,
        onTimeUp = {
            // Registrar el descanso únicamente cuando se completan los 20 segundos.
            val appContext = context.applicationContext
            scope.launch {
                val usageData = withContext(Dispatchers.IO) {
                    UsageStatsService().getDailyUsage(appContext)
                }
                if (usageData != null) {
                    VisualRestPreference.markBreakCompleted(appContext, usageData.totalUsageMillis)
                }
            }
        },
        onCancel = onDismiss,
        onFinish = onDismiss
    )
}
