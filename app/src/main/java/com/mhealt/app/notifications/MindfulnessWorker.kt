package com.mhealt.app.notifications

import android.content.Context
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.mhealt.app.data.local.preferences.AccountPreferences
import com.mhealt.app.data.local.preferences.MindfulnessPreference
import com.mhealt.app.domain.usecase.MindfulnessReminderRules
import com.mhealt.app.domain.usecase.SuggestMindfulnessTaskUseCase
import java.time.LocalTime

/**
 * Sugiere una tarea de mindfulness cuando pasó la frecuencia elegida (0.16.0).
 *
 * Solo avisa entre las 7:00 y las 22:00 ([MindfulnessReminderRules]) y elige al azar
 * una tarea acorde al momento del día ([SuggestMindfulnessTaskUseCase]), distinta de
 * la última sugerida.
 *
 * @since 0.16.0
 */
class MindfulnessWorker(
    context: Context,
    workerParams: WorkerParameters
) : Worker(context, workerParams) {

    override fun doWork(): Result {
        if (AccountPreferences.currentUid() == null) return Result.success()

        val preference = MindfulnessPreference(applicationContext)
        if (!preference.isReminderEnabled()) return Result.success()

        val now = System.currentTimeMillis()
        val hour = LocalTime.now().hour
        val due = MindfulnessReminderRules.isDue(
            nowMillis = now,
            hour = hour,
            lastSuggestedAtMillis = preference.getLastSuggestedAt(),
            intervalMinutes = preference.getIntervalMinutes()
        )
        if (!due) return Result.success()

        val task = SuggestMindfulnessTaskUseCase()(hour, preference.getLastSuggestedId())
            ?: return Result.success()

        NotificationHelper.showMindfulnessNotification(applicationContext, task)
        preference.markSuggested(task.id, now)
        return Result.success()
    }
}
