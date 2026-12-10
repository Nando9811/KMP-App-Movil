package com.mhealt.app.notifications

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.core.content.edit
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.mhealt.app.data.local.preferences.FeedbackPreference
import java.util.concurrent.TimeUnit

/**
 * Modo concentración de las tareas del día: mientras dura una tarea, el celular solo deja
 * pasar llamadas (usa "No molestar" con prioridad solo para llamadas).
 *
 * - Solo funciona si el usuario lo activó en Perfil → Configuración y le dio a Equilibria el
 *   acceso a "No molestar" (lo puede quitar cuando quiera).
 * - Guarda cómo estaba "No molestar" antes y lo deja igual al terminar o cancelar la tarea.
 * - Si la app se cierra a mitad de la tarea, un trabajo de respaldo lo restaura al acabar el
 *   tiempo, y también se restaura la próxima vez que se abre la app.
 *
 * @since 0.13.0
 */
object FocusMode {

    private const val PREFERENCES = "mhealt_focus_state"
    private const val KEY_ACTIVE = "active"
    private const val KEY_FILTER = "previous_filter"
    private const val KEY_CATEGORIES = "previous_categories"
    private const val KEY_CALLS = "previous_call_senders"
    private const val KEY_MESSAGES = "previous_message_senders"
    private const val KEY_VISUAL = "previous_visual_effects"
    private const val RESTORE_WORK = "mhealt_focus_restore"
    private const val SAFETY_MARGIN_MINUTES = 2L

    private fun manager(context: Context) =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    // Estado del celular, no de una cuenta: por eso no usa AccountPreferences.
    private fun preferences(context: Context) =
        context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)

    /** `true` si Equilibria tiene acceso a "No molestar". */
    fun hasAccess(context: Context): Boolean = manager(context).isNotificationPolicyAccessGranted

    /** Abre la pantalla de Android para dar o quitar el acceso a "No molestar". */
    fun openAccessSettings(context: Context) {
        context.startActivity(
            Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    /**
     * Activa "solo llamadas" si el usuario lo eligió y hay acceso.
     *
     * @param context contexto de la app.
     * @param durationMinutes duración de la tarea; sirve para el respaldo que lo apaga.
     * @return `true` si quedó activo.
     */
    fun start(context: Context, durationMinutes: Int): Boolean {
        if (!FeedbackPreference.current(context).focusSilence || !hasAccess(context)) return false
        val nm = manager(context)
        val prefs = preferences(context)
        if (!prefs.getBoolean(KEY_ACTIVE, false)) {
            val policy = nm.notificationPolicy
            prefs.edit(commit = true) {
                putBoolean(KEY_ACTIVE, true)
                putInt(KEY_FILTER, nm.currentInterruptionFilter)
                putInt(KEY_CATEGORIES, policy.priorityCategories)
                putInt(KEY_CALLS, policy.priorityCallSenders)
                putInt(KEY_MESSAGES, policy.priorityMessageSenders)
                putInt(KEY_VISUAL, policy.suppressedVisualEffects)
            }
        }
        val callsOnly = NotificationManager.Policy(
            NotificationManager.Policy.PRIORITY_CATEGORY_CALLS or NotificationManager.Policy.PRIORITY_CATEGORY_REPEAT_CALLERS,
            NotificationManager.Policy.PRIORITY_SENDERS_ANY,
            NotificationManager.Policy.PRIORITY_SENDERS_ANY
        )
        return runCatching {
            nm.notificationPolicy = callsOnly
            nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
            scheduleRestore(context, durationMinutes.toLong() + SAFETY_MARGIN_MINUTES)
            true
        }.getOrElse {
            stop(context)
            false
        }
    }

    /**
     * Deja "No molestar" como estaba antes de la tarea. No hace nada si no estaba activo.
     *
     * @param context contexto de la app.
     */
    fun stop(context: Context) {
        val prefs = preferences(context)
        if (!prefs.getBoolean(KEY_ACTIVE, false)) return
        if (hasAccess(context)) {
            val nm = manager(context)
            runCatching {
                nm.notificationPolicy = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    NotificationManager.Policy(
                        prefs.getInt(KEY_CATEGORIES, 0),
                        prefs.getInt(KEY_CALLS, 0),
                        prefs.getInt(KEY_MESSAGES, 0),
                        prefs.getInt(KEY_VISUAL, 0)
                    )
                } else {
                    NotificationManager.Policy(
                        prefs.getInt(KEY_CATEGORIES, 0),
                        prefs.getInt(KEY_CALLS, 0),
                        prefs.getInt(KEY_MESSAGES, 0)
                    )
                }
                nm.setInterruptionFilter(
                    prefs.getInt(KEY_FILTER, NotificationManager.INTERRUPTION_FILTER_ALL)
                )
            }
        }
        prefs.edit(commit = true) { clear() }
        WorkManager.getInstance(context).cancelUniqueWork(RESTORE_WORK)
    }

    private fun scheduleRestore(context: Context, delayMinutes: Long) {
        WorkManager.getInstance(context).enqueueUniqueWork(
            RESTORE_WORK,
            ExistingWorkPolicy.REPLACE,
            OneTimeWorkRequestBuilder<FocusRestoreWorker>()
                .setInitialDelay(delayMinutes, TimeUnit.MINUTES)
                .build()
        )
    }
}

/**
 * Respaldo del modo concentración: deja "No molestar" como estaba si la tarea no lo apagó
 * (por ejemplo, porque se cerró la app).
 *
 * @since 0.13.0
 */
class FocusRestoreWorker(context: Context, params: WorkerParameters) : Worker(context, params) {
    /** Restaura "No molestar". */
    override fun doWork(): Result {
        FocusMode.stop(applicationContext)
        return Result.success()
    }
}
