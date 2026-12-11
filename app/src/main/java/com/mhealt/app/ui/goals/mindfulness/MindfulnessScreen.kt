package com.mhealt.app.ui.goals.mindfulness

import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mhealt.app.data.local.preferences.MindfulnessPreference
import com.mhealt.app.data.local.preferences.RelaxSoundPreference
import com.mhealt.app.domain.model.mindfulness.DayMoment
import com.mhealt.app.domain.model.mindfulness.MindfulnessCatalog
import com.mhealt.app.domain.model.mindfulness.MindfulnessCategory
import com.mhealt.app.domain.model.mindfulness.MindfulnessTask
import com.mhealt.app.domain.usecase.MindfulnessReminderRules
import com.mhealt.app.domain.usecase.SuggestMindfulnessTaskUseCase
import com.mhealt.app.notifications.MindfulnessLaunch
import com.mhealt.app.notifications.MindfulnessWorkScheduler
import com.mhealt.app.notifications.NotificationHelper
import com.mhealt.app.ui.components.FocusSessionScreen
import java.time.LocalTime

private val BackgroundLavender = Color(0xFFFBF8FF)
private val TextPrimary = Color(0xFF292333)
private val TextSecondary = Color(0xFF756D7D)
private val Accent = Color(0xFF2E9E7B)
private val DoneGreen = Color(0xFF2E9E7B)

/**
 * Módulo de mindfulness con movimiento ligero (0.16.0), dentro de Objetivos.
 *
 * - Recordatorio: se activa o desactiva y se elige cada cuánto sugiere una tarea. Las
 *   sugerencias llegan solo entre las 7:00 y las 22:00 y se eligen al azar según el
 *   momento del día ([SuggestMindfulnessTaskUseCase]).
 * - "Sugerirme una ahora" elige una tarea para este momento del día.
 * - Las 40 tareas, en seis grupos, como tarjetas del mismo tamaño con su logo y nombre
 *   (igual que las insignias). Al tocar una se abre el detalle: cuánto dura, en qué
 *   momento conviene, las instrucciones paso a paso e "Iniciar".
 * - "Iniciar" abre la pantalla completa con cuenta regresiva ([FocusSessionScreen]), que
 *   fija la app y silencia el celular según los ajustes del usuario, como las demás tareas.
 *   Solo al terminar el tiempo la tarea queda como realizada hoy.
 *
 * Si la app se abrió tocando una sugerencia, se muestra el detalle de esa tarea ([MindfulnessLaunch]).
 *
 * @param onBack vuelve a Objetivos.
 * @since 0.16.0
 */
@Composable
fun MindfulnessScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val preference = remember(context) { MindfulnessPreference(appContext) }

    var reminderEnabled by remember { mutableStateOf(preference.isReminderEnabled()) }
    var intervalMinutes by remember { mutableIntStateOf(preference.getIntervalMinutes()) }
    var doneToday by remember { mutableStateOf(preference.getDoneToday()) }
    var totalDone by remember { mutableIntStateOf(preference.getTotalDone()) }
    val canNotify = remember(reminderEnabled) { NotificationHelper.hasNotificationPermission(context) }

    // Tarea abierta en detalle y tarea en curso (por id, para sobrevivir al giro de pantalla).
    var detailTaskId by rememberSaveable { mutableStateOf<Int?>(null) }
    var focusTaskId by rememberSaveable { mutableStateOf<Int?>(null) }
    var focusEndsAt by rememberSaveable { mutableLongStateOf(0L) }
    var registeredFocus by rememberSaveable { mutableLongStateOf(0L) }

    // Viene de tocar una sugerencia: se abre su detalle.
    val pendingTaskId by MindfulnessLaunch.pendingTaskId.collectAsState()
    LaunchedEffect(pendingTaskId) {
        val id = pendingTaskId ?: return@LaunchedEffect
        if (focusTaskId == null && MindfulnessCatalog.byId(id) != null) detailTaskId = id
        MindfulnessLaunch.consume()
    }

    val moment = remember { DayMoment.fromHour(LocalTime.now().hour) }

    Scaffold(containerColor = BackgroundLavender) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(BackgroundLavender)
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver", tint = TextPrimary)
                }
                Text(
                    text = "Mindfulness en movimiento",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            }

            Text(
                text = "Pequeñas tareas de atención plena con movimiento ligero: escaneo corporal, " +
                        "yoga, tai chi, estiramientos, relajación y tareas del hogar.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )

            ReminderCard(
                enabled = reminderEnabled,
                intervalMinutes = intervalMinutes,
                canNotify = canNotify,
                onEnabledChange = { on ->
                    reminderEnabled = on
                    preference.setReminderEnabled(on)
                    if (on) MindfulnessWorkScheduler.schedule(appContext)
                    else MindfulnessWorkScheduler.cancel(appContext)
                },
                onIntervalChange = { minutes ->
                    intervalMinutes = minutes
                    preference.setIntervalMinutes(minutes)
                }
            )

            SuggestCard(
                moment = moment,
                doneToday = doneToday.size,
                totalDone = totalDone,
                onSuggest = {
                    SuggestMindfulnessTaskUseCase()(LocalTime.now().hour, excludeId = detailTaskId)
                        ?.let { detailTaskId = it.id }
                }
            )

            MindfulnessCategory.entries.forEach { category ->
                CategorySection(
                    category = category,
                    tasks = MindfulnessCatalog.byCategory(category),
                    doneToday = doneToday,
                    onSelect = { detailTaskId = it.id }
                )
            }

            Text(
                text = "Son ejercicios suaves. Muévete sin forzar y detente si algo duele o te mareas.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
            Spacer(Modifier.height(8.dp))
        }
    }

    detailTaskId?.let(MindfulnessCatalog::byId)?.let { task ->
        TaskDetailDialog(
            task = task,
            doneToday = task.id in doneToday,
            onDismiss = { detailTaskId = null },
            onStart = {
                detailTaskId = null
                focusEndsAt = SystemClock.elapsedRealtime() + task.durationMinutes * 60_000L
                focusTaskId = task.id
            }
        )
    }

    focusTaskId?.let(MindfulnessCatalog::byId)?.let { task ->
        val style = styleOf(task.category)
        val relax = remember { RelaxSoundPreference.current(context) }
        // Las tareas quietas (escaneo y relajación) pueden tener sonido de fondo.
        val calm = task.category == MindfulnessCategory.ESCANEO_CORPORAL ||
                task.category == MindfulnessCategory.RELAJACION_MUSCULAR
        FocusSessionScreen(
            title = task.title,
            instruction = task.instructionText,
            icon = iconOf(task),
            accent = style.color,
            totalMillis = task.durationMinutes * 60_000L,
            endsAtElapsed = focusEndsAt,
            stayMessage = "Quédate aquí hasta que termine el tiempo. La pantalla queda fija mientras tanto.",
            cancelLabel = "Cancelar tarea",
            cancelQuestion = "¿Cancelar la tarea?",
            cancelExplanation = "Si sales ahora no quedará como realizada. Puedes volver a empezarla cuando quieras.",
            finishLabel = "Terminar",
            finishedMessage = "¡Bien hecho! Completaste «${task.title}».",
            onTimeUp = {
                // Se registra una sola vez por sesión, aunque se gire la pantalla.
                if (registeredFocus != focusEndsAt) {
                    registeredFocus = focusEndsAt
                    preference.markDone(task.id)
                    doneToday = preference.getDoneToday()
                    totalDone = preference.getTotalDone()
                }
            },
            onCancel = { focusTaskId = null },
            onFinish = { focusTaskId = null },
            ambientSound = if (calm) relax.breathingSound else null,
            ambientVolume = relax.volume,
            ambientStartsOn = relax.breathingOn
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReminderCard(
    enabled: Boolean,
    intervalMinutes: Int,
    canNotify: Boolean,
    onEnabledChange: (Boolean) -> Unit,
    onIntervalChange: (Int) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = Accent, modifier = Modifier.size(28.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Recordatorio", fontWeight = FontWeight.SemiBold, color = TextPrimary)
                    Text(
                        text = if (enabled) "Te sugerirá una tarea ${formatInterval(intervalMinutes).lowercase()}"
                        else "Activa el recordatorio para recibir sugerencias",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                Switch(checked = enabled, onCheckedChange = onEnabledChange)
            }

            if (enabled) {
                Text("¿Cada cuánto quieres una sugerencia?", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MindfulnessReminderRules.INTERVAL_OPTIONS.forEach { minutes ->
                        FilterChip(
                            selected = minutes == intervalMinutes,
                            onClick = { onIntervalChange(minutes) },
                            label = { Text(formatDuration(minutes)) }
                        )
                    }
                }
                Text(
                    text = "Solo entre las 7:00 a. m. y las 10:00 p. m. La tarea se elige al azar según el " +
                            "momento del día: más activas en la mañana y más tranquilas en la noche.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                if (!canNotify) {
                    Text(
                        text = "Las notificaciones de la app están desactivadas: actívalas en los ajustes del celular para recibir las sugerencias.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
private fun SuggestCard(moment: DayMoment, doneToday: Int, totalDone: Int, onSuggest: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFDFF3EC))
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "Ahora es de ${moment.label.lowercase()}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary
            )
            Text(
                text = when (doneToday) {
                    0 -> "Hoy aún no haces ninguna tarea."
                    1 -> "Hoy hiciste 1 tarea."
                    else -> "Hoy hiciste $doneToday tareas."
                } + " En total: $totalDone.",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF3E5A50)
            )
            Button(
                onClick = onSuggest,
                colors = ButtonDefaults.buttonColors(containerColor = Accent)
            ) {
                Icon(Icons.Filled.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(8.dp))
                Text("Sugerirme una ahora")
            }
        }
    }
}

@Composable
private fun CategorySection(
    category: MindfulnessCategory,
    tasks: List<MindfulnessTask>,
    doneToday: Set<Int>,
    onSelect: (MindfulnessTask) -> Unit
) {
    val style = styleOf(category)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(style.icon, contentDescription = null, tint = style.color, modifier = Modifier.size(22.dp))
            Text(
                text = "${category.label} (${tasks.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary
            )
        }
        Text(category.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        tasks.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { task ->
                    TaskTile(
                        task = task,
                        done = task.id in doneToday,
                        onClick = { onSelect(task) },
                        modifier = Modifier.weight(1f)
                    )
                }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

// Tarjeta como las de las insignias: logo y nombre, todas del mismo tamaño.
@Composable
private fun TaskTile(task: MindfulnessTask, done: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val style = styleOf(task.category)
    Card(
        modifier = modifier
            .height(TILE_HEIGHT)
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = style.light)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically)
        ) {
            TaskMedal(task = task, done = done, size = 48.dp)
            Text(
                text = task.title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                color = TextPrimary
            )
        }
    }
}

// Logo de la tarea en un círculo blanco, con un ✓ si ya se hizo hoy.
@Composable
private fun TaskMedal(task: MindfulnessTask, done: Boolean, size: Dp) {
    val style = styleOf(task.category)
    Box(contentAlignment = Alignment.BottomEnd) {
        Icon(
            imageVector = iconOf(task),
            contentDescription = null,
            tint = style.color,
            modifier = Modifier
                .size(size)
                .background(Color.White.copy(alpha = 0.8f), CircleShape)
                .padding(size * 0.18f)
        )
        if (done) {
            Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = "Hecha hoy",
                tint = DoneGreen,
                modifier = Modifier
                    .size(size * 0.38f)
                    .background(Color.White, CircleShape)
            )
        }
    }
}

// Detalle: logo y nombre grandes, duración, momentos del día, instrucciones e "Iniciar".
@Composable
private fun TaskDetailDialog(task: MindfulnessTask, doneToday: Boolean, onDismiss: () -> Unit, onStart: () -> Unit) {
    val style = styleOf(task.category)
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            Button(onClick = onStart, colors = ButtonDefaults.buttonColors(containerColor = style.color)) {
                Text("Iniciar")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cerrar") } },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TaskMedal(task = task, done = doneToday, size = 96.dp)
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(task.category.label, style = MaterialTheme.typography.labelLarge, color = style.color)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.Schedule, contentDescription = null, modifier = Modifier.size(16.dp), tint = TextSecondary)
                    Text(
                        text = "${task.durationMinutes} min · " +
                                DayMoment.entries.filter { it in task.moments }.joinToString(", ") { it.label },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                if (doneToday) {
                    Text("✓ Ya la hiciste hoy", style = MaterialTheme.typography.labelMedium, color = DoneGreen)
                }
                Text(task.summary, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
                Text(
                    text = "Cómo hacerla",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.fillMaxWidth()
                )
                task.steps.forEachIndexed { index, step ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("${index + 1}.", fontWeight = FontWeight.SemiBold, color = style.color)
                        Text(step, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                Text(
                    text = "Al iniciar, la pantalla queda fija hasta que termine el tiempo.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
            }
        }
    )
}

private val TILE_HEIGHT = 128.dp

/** "30 min", "1 h", "1 h 30 min". */
internal fun formatDuration(minutes: Int): String {
    val h = minutes / 60
    val m = minutes % 60
    return when {
        h > 0 && m > 0 -> "$h h $m min"
        h > 0 -> "$h h"
        else -> "$m min"
    }
}

/** "Cada 2 h", "Cada 30 min". */
internal fun formatInterval(minutes: Int): String = "Cada ${formatDuration(minutes)}"
