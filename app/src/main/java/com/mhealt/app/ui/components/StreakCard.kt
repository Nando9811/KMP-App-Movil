package com.mhealt.app.ui.components

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mhealt.app.data.local.preferences.AccountPreferences
import com.mhealt.app.domain.model.StreakInfo

private val FlameOrange = Color(0xFFE8710A)
private val FlameLight = Color(0xFFFFEFE0)

/**
 * Tarjeta de racha sin celular, como la de Duolingo.
 * Muestra los días seguidos, la mejor racha, si hoy ya cuenta y el protector semanal.
 * Desde 0.13.0 la llama crece con la racha y se apaga al perderla ([StreakFlame]); al tocarla
 * se abre el calendario del mes ([StreakCalendarDialog]).
 * [refreshKey]: cuando cambia (ej. al realizar una tarea) se vuelve a calcular.
 *
 * @since 0.8.0
 */
@Composable
fun StreakCard(
    modifier: Modifier = Modifier,
    refreshKey: Any? = null,
    streakViewModel: StreakViewModel = viewModel()
) {
    val streak by streakViewModel.streak.collectAsStateWithLifecycle()

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { streakViewModel.refresh() }
    LaunchedEffect(refreshKey) { streakViewModel.refresh() }

    val info = streak ?: StreakInfo()
    val context = LocalContext.current
    var showCalendar by rememberSaveable { mutableStateOf(false) }

    // La llama se apaga con animación la primera vez que se ve la racha perdida (0.13.0).
    val loaded = streak
    val justLost = remember(loaded?.current) {
        if (loaded == null) false else StreakSeen.update(context, loaded.current)
    }

    Card(
        onClick = { showCalendar = true },
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = FlameLight)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Al tocar la llama (o la tarjeta) se abre el calendario del mes (0.13.0).
            StreakFlame(
                days = info.current,
                size = 44.dp,
                justLost = justLost,
                modifier = Modifier.semantics { contentDescription = "Ver calendario de la racha" }
            )
            Spacer(Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Racha · ${daysText(info.current)}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = FlameOrange
                )
                Text(
                    text = statusText(info, isLoading = streak == null),
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "Mejor: ${daysText(info.best)} · " +
                            if (info.protectorUsedThisWeek) "🛡️ Protector usado esta semana"
                            else "🛡️ Protector disponible",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                Icons.Default.CalendarMonth,
                contentDescription = null,
                tint = FlameOrange
            )
        }
    }

    if (showCalendar) {
        StreakCalendarDialog(info = info, onDismiss = { showCalendar = false })
    }
}

// Última racha vista por la cuenta, para animar la llama al apagarse una sola vez (0.13.0).
private object StreakSeen {
    private const val PREFERENCES = "mhealt_streak_ui"
    private const val KEY_LAST = "last_seen_streak"

    // Guarda [current] y devuelve true si antes había racha y ahora es 0.
    fun update(context: Context, current: Int): Boolean {
        val preferences = AccountPreferences.get(context, PREFERENCES)
        val previous = preferences.getInt(KEY_LAST, 0)
        if (previous != current) preferences.edit { putInt(KEY_LAST, current) }
        return previous > 0 && current == 0
    }
}

private fun daysText(days: Int): String = if (days == 1) "1 día" else "$days días"

private fun statusText(info: StreakInfo, isLoading: Boolean): String = when {
    isLoading -> "Calculando tu racha…"
    info.activeToday -> "¡Hoy ya cuenta! Sigue así."
    info.current > 0 -> "Haz una tarea o pausa hoy para mantenerla."
    else -> "Haz una tarea o pausa hoy para empezar tu racha."
}