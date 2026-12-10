
package com.mhealt.app.notifications

import android.content.Context
import androidx.work.workDataOf
import com.mhealt.app.data.local.preferences.ReminderPreference
import com.mhealt.app.data.local.preferences.ReminderTime
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import java.util.Calendar
import java.util.concurrent.TimeUnit

/**
 * Programa y cancela los recordatorios diarios de MHealt
 * utilizando WorkManager y las horas configuradas por el usuario.
 *
 * Desde 0.13.0 hay hasta [ReminderPreference.MAX_REMINDERS] avisos al día: cada uno es un
 * trabajo único (`mhealt_daily_reminder_{n}`) que, al mostrarse, programa el del día siguiente.
 *
 * @since 0.4.0
 */
object DailyReminderScheduler {

    private const val WORK_NAME = "mhealt_daily_reminder"

    /** Dato del trabajo con el número de recordatorio (0, 1 o 2). */
    internal const val KEY_SLOT = "reminder_slot"

    private fun workName(slot: Int) = "${WORK_NAME}_$slot"

    /**
     * Programa los recordatorios a las horas guardadas, reemplazando los anteriores.
     *
     * Si están desactivados, cancela todos. Si una hora ya pasó hoy, la programa para mañana.
     *
     * @param context contexto de la app.
     */
    fun schedule(context: Context) {
        val preferences = ReminderPreference(context)
        cancel(context)
        if (!preferences.isReminderEnabled()) return

        preferences.getReminderTimes().forEachIndexed { slot, time ->
            WorkManager.getInstance(context).enqueueUniqueWork(
                workName(slot),
                ExistingWorkPolicy.REPLACE,
                createReminderRequest(time, slot)
            )
        }
    }

    /**
     * Programa para mañana el recordatorio [slot]; lo llama [DailyReminderWorker] después de mostrar el aviso.
     *
     * No hace nada si los recordatorios están desactivados o ese recordatorio ya no existe.
     *
     * @param context contexto de la app.
     * @param slot número del recordatorio (0 a 2).
     */
    fun scheduleNext(context: Context, slot: Int) {
        val preferences = ReminderPreference(context)
        if (!preferences.isReminderEnabled()) return
        val time = preferences.getReminderTimes().getOrNull(slot) ?: return

        WorkManager.getInstance(context).enqueueUniqueWork(
            workName(slot),
            ExistingWorkPolicy.APPEND_OR_REPLACE,
            createReminderRequest(time, slot)
        )
    }

    /**
     * Cancela todos los recordatorios programados (también el de versiones anteriores).
     *
     * @param context contexto de la app.
     */
    fun cancel(context: Context) {
        val workManager = WorkManager.getInstance(context)
        workManager.cancelUniqueWork(WORK_NAME)
        repeat(ReminderPreference.MAX_REMINDERS) { workManager.cancelUniqueWork(workName(it)) }
    }

    // Calcula el tiempo que falta para la siguiente vez que llega esa hora.
    private fun createReminderRequest(time: ReminderTime, slot: Int): androidx.work.OneTimeWorkRequest {
        val now = Calendar.getInstance()

        val nextReminder = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, time.hour)
            set(Calendar.MINUTE, time.minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)

            if (timeInMillis <= now.timeInMillis) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        val delay = nextReminder.timeInMillis - now.timeInMillis

        return OneTimeWorkRequestBuilder<DailyReminderWorker>()
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .setInputData(workDataOf(KEY_SLOT to slot))
            .build()
    }
}
