package com.mhealt.app.notifications

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.mhealt.app.data.local.preferences.MindfulnessPreference
import java.util.concurrent.TimeUnit

/**
 * Programa y cancela la revisión del recordatorio de mindfulness (0.16.0).
 *
 * WorkManager revisa cada 15 minutos (el mínimo que permite Android) y
 * [MindfulnessWorker] decide si ya pasó la frecuencia elegida. Por eso el aviso
 * puede llegar hasta unos 15 minutos después de lo exacto.
 *
 * @since 0.16.0
 */
object MindfulnessWorkScheduler {

    private const val WORK_NAME = "mhealt_mindfulness_check"

    /** Programa la revisión periódica (si ya estaba programada, la deja igual). */
    fun schedule(context: Context) {
        val work = PeriodicWorkRequestBuilder<MindfulnessWorker>(15, TimeUnit.MINUTES).build()
        WorkManager.getInstance(context)
            .enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, work)
    }

    /** Cancela la revisión periódica. */
    fun cancel(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
    }

    /** Programa o cancela según la configuración guardada (se llama al abrir la app). */
    fun sync(context: Context) {
        if (MindfulnessPreference(context).isReminderEnabled()) schedule(context) else cancel(context)
    }
}
