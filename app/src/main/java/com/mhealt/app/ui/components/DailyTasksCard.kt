package com.mhealt.app.ui.components

import android.os.SystemClock
import com.mhealt.app.data.local.preferences.FeedbackPreference
import com.mhealt.app.data.local.study.StudyLog
import com.mhealt.app.notifications.FocusMode

import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mhealt.app.data.local.TaskNoteStore
import com.mhealt.app.data.repository.AuthRepositoryImpl
import com.mhealt.app.domain.model.ActivityDifficulty
import com.mhealt.app.domain.model.ActivityTask
import com.mhealt.app.domain.model.DailyProgress
import com.mhealt.app.domain.usecase.GetCurrentUserUseCase
import java.time.LocalDate

/**
 * Tarjeta "Puntos de hoy" de Inicio.
 * Muestra los puntos del día (tareas + pausas) sobre el máximo y las 5 tareas del día.
 * Desde 0.13.0 cada tarea es una tarjeta del mismo tamaño con ícono y título; al tocarla se abre
 * el detalle (qué hacer, puntos, duración) con "Realizar" y, una vez por tarea, "Cambiar" por
 * otra de la misma dificultad.
 * "Realizar" abre la tarea en pantalla completa con el tiempo restante ([TaskFocusScreen], 0.13.0):
 * solo al acabar el tiempo se puede marcar como realizada.
 * Las tareas que piden anotar algo permiten escribir una nota que se guarda solo en el celular.
 *
 * @since 0.8.0
 */
@Composable
fun DailyTasksCard(
    tasks: List<ActivityTask>,
    completedTaskIds: Set<Int>,
    swappedSlots: Set<Int>,
    todayPoints: Int,
    savingTaskId: Int?,
    swappingSlot: Int?,
    showError: Boolean,
    onComplete: (ActivityTask) -> Unit,
    onSwap: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val isBusy = savingTaskId != null || swappingSlot != null

    // Notas locales: separadas por usuario y día.
    val context = LocalContext.current
    val noteStore = remember(context) { TaskNoteStore(context) }
    val uid = remember { GetCurrentUserUseCase(AuthRepositoryImpl())()?.uid.orEmpty() }
    val today = remember { LocalDate.now().toString() }
    var noteTask by remember { mutableStateOf<ActivityTask?>(null) }
    // Tarea abierta en detalle (por su posición, para poder cambiarla).
    var detailSlot by remember { mutableStateOf<Int?>(null) }
    // Cambia al guardar una nota, para volver a leer cuáles tienen nota.
    var notesVersion by remember { mutableIntStateOf(0) }
    // Tarea en curso en pantalla completa (0.13.0): su id y cuándo termina.
    var focusTaskId by rememberSaveable { mutableStateOf<Int?>(null) }
    var focusEndsAt by rememberSaveable { mutableLongStateOf(0L) }
    fun startFocus(task: ActivityTask) {
        focusEndsAt = SystemClock.elapsedRealtime() + task.durationMinutes * 60_000L
        focusTaskId = task.id
        // Analítica de uso: tarea empezada y con qué modo de concentración.
        val settings = FeedbackPreference.current(context)
        StudyLog.taskStarted(
            context,
            focusSilence = settings.focusSilence && FocusMode.hasAccess(context),
            pinned = settings.focusPin
        )
    }

    Card(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Puntos de hoy",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "$todayPoints / ${DailyProgress.MAX_DAILY_POINTS} pts",
                    style = MaterialTheme.typography.labelLarge
                )
            }

            LinearProgressIndicator(
                progress = {
                    (todayPoints.toFloat() / DailyProgress.MAX_DAILY_POINTS).coerceIn(0f, 1f)
                },
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                text = "Suma con tus tareas del día y con las pausas saludables.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (showError) {
                Text(
                    text = "No pude cargar tus puntos. Inténtalo de nuevo.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Text(
                text = "Tareas del día",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )

            Text(
                text = "Toca una tarea para ver qué hacer.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Cuadrícula de 3 columnas con tarjetas del mismo tamaño: ícono y título.
            tasks.withIndex().chunked(3).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { (index, task) ->
                        TaskTile(
                            task = task,
                            isDone = task.id in completedTaskIds,
                            isWorking = task.id == savingTaskId || index == swappingSlot,
                            onClick = { detailSlot = index },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }

    detailSlot?.let { index ->
        val task = tasks.getOrNull(index)
        if (task == null) {
            detailSlot = null
        } else {
            val isDone = task.id in completedTaskIds
            TaskDetailDialog(
                task = task,
                isDone = isDone,
                canSwap = !isDone && index !in swappedSlots,
                hasNote = remember(task.id, notesVersion) {
                    task.requiresWriting && noteStore.get(uid, today, task.id).isNotEmpty()
                },
                enabled = !isBusy,
                onDismiss = { detailSlot = null },
                onComplete = { detailSlot = null; startFocus(task) },
                onSwap = { detailSlot = null; onSwap(index) },
                onOpenNote = { detailSlot = null; noteTask = task }
            )
        }
    }

    noteTask?.let { task ->
        TaskNoteDialog(
            task = task,
            initialText = noteStore.get(uid, today, task.id),
            isDone = task.id in completedTaskIds,
            onDismiss = { noteTask = null },
            onSave = { text ->
                noteStore.save(uid, today, task.id, text)
                notesVersion++
                noteTask = null
            },
            onSaveAndComplete = { text ->
                noteStore.save(uid, today, task.id, text)
                notesVersion++
                noteTask = null
                startFocus(task)
            }
        )
    }

    // Pantalla completa con el tiempo restante (0.13.0).
    val focusTask = tasks.firstOrNull { it.id == focusTaskId }
    if (focusTask != null) {
        var note by remember(focusTask.id) { mutableStateOf(noteStore.get(uid, today, focusTask.id)) }
        fun saveNote() {
            if (focusTask.requiresWriting) {
                noteStore.save(uid, today, focusTask.id, note)
                notesVersion++
            }
        }
        TaskFocusScreen(
            task = focusTask,
            endsAtElapsed = focusEndsAt,
            note = note,
            onNoteChange = { note = it },
            onCancel = {
                saveNote()
                val startedAt = focusEndsAt - focusTask.durationMinutes * 60_000L
                StudyLog.taskCancelled(
                    context,
                    taskId = focusTask.id,
                    durationMinutes = focusTask.durationMinutes,
                    elapsedSeconds = ((SystemClock.elapsedRealtime() - startedAt) / 1000).coerceAtLeast(0)
                )
                focusTaskId = null
            },
            onFinish = {
                saveNote()
                focusTaskId = null
                onComplete(focusTask)
            }
        )
    } else if (focusTaskId != null) {
        focusTaskId = null
    }
}

// Tarjeta de una tarea: ícono y título; verde con ✓ si ya se hizo.
@Composable
private fun TaskTile(
    task: ActivityTask,
    isDone: Boolean,
    isWorking: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val style = taskIconOf(task)
    Card(
        modifier = modifier
            .height(TASK_TILE_HEIGHT)
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = if (isDone) DoneBackground else MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically)
        ) {
            Box(contentAlignment = Alignment.BottomEnd) {
                Icon(
                    imageVector = style.icon,
                    contentDescription = null,
                    tint = style.color,
                    modifier = Modifier
                        .size(44.dp)
                        .background(Color.White.copy(alpha = 0.8f), CircleShape)
                        .padding(9.dp)
                )
                when {
                    isWorking -> CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    isDone -> Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = "Realizada",
                        tint = DoneColor,
                        modifier = Modifier
                            .size(18.dp)
                            .background(Color.White, CircleShape)
                    )
                }
            }
            Text(
                text = task.title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (isDone) "Realizada" else "+${task.points} pts",
                style = MaterialTheme.typography.labelSmall,
                color = if (isDone) DoneColor else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// Detalle de una tarea: ícono y título grandes, qué hacer, dificultad, puntos, duración y acciones.
@Composable
private fun TaskDetailDialog(
    task: ActivityTask,
    isDone: Boolean,
    canSwap: Boolean,
    hasNote: Boolean,
    enabled: Boolean,
    onDismiss: () -> Unit,
    onComplete: () -> Unit,
    onSwap: () -> Unit,
    onOpenNote: () -> Unit
) {
    val style = taskIconOf(task)
    AlertDialog(
        onDismissRequest = onDismiss,
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = style.icon,
                    contentDescription = null,
                    tint = style.color,
                    modifier = Modifier
                        .size(96.dp)
                        .background(style.color.copy(alpha = 0.12f), CircleShape)
                        .padding(20.dp)
                )
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = task.instruction,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AssistChip(onClick = {}, label = { Text("${difficultyLabel(task.difficulty)} · +${task.points} pts") })
                    AssistChip(onClick = {}, label = { Text("${task.durationMinutes} min") })
                }
                if (task.requiresWriting) {
                    TextButton(onClick = onOpenNote) {
                        Text(if (hasNote) "📝 Ver mi nota" else "✏️ Escribir aquí")
                    }
                }
                if (isDone) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = DoneColor)
                        Spacer(Modifier.width(6.dp))
                        Text("Ya la realizaste hoy", style = MaterialTheme.typography.labelLarge, color = DoneColor)
                    }
                }
            }
        },
        confirmButton = {
            if (isDone) {
                TextButton(onClick = onDismiss) { Text("Cerrar") }
            } else {
                FilledTonalButton(onClick = onComplete, enabled = enabled) { Text("Realizar") }
            }
        },
        dismissButton = if (!isDone && canSwap) {
            {
                TextButton(onClick = onSwap, enabled = enabled) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Cambiar")
                }
            }
        } else if (!isDone) {
            { TextButton(onClick = onDismiss) { Text("Cerrar") } }
        } else null
    )
}

private val TASK_TILE_HEIGHT = 150.dp
private val DoneColor = Color(0xFF2E9E7B)
private val DoneBackground = Color(0xFFE4F4EE)

private fun difficultyLabel(difficulty: ActivityDifficulty): String = when (difficulty) {
    ActivityDifficulty.EASY -> "Fácil"
    ActivityDifficulty.MEDIUM -> "Media"
    ActivityDifficulty.HARD -> "Difícil"
}