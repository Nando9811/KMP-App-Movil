
package com.mhealt.app.notifications

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

/**
 * Programa y cancela la revisión periódica del descanso visual
 * (cada 15 minutos) con WorkManager.
 *
 * @since 0.4.0
 */
object VisualRestWorkScheduler {

    private const val PERIODIC_WORK_NAME = "mhealt_visual_rest_check"
    private const val IMMEDIATE_WORK_NAME = "mhealt_visual_rest_immediate_check"

    /**
     * Programa la comprobación periódica del descanso visual.
     */
    fun schedule(context: Context) {

        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.NOT_REQUIRED)
            .build()

        val periodicWork = PeriodicWorkRequestBuilder<VisualRestWorker>(
            15,
            TimeUnit.MINUTES
        )
            .setConstraints(constraints)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            periodicWork
        )

        // Ejecutar una primera comprobación sin esperar 15 minutos.
        val immediateWork = OneTimeWorkRequestBuilder<VisualRestWorker>()
            .setConstraints(constraints)
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            IMMEDIATE_WORK_NAME,
            ExistingWorkPolicy.KEEP,
            immediateWork
        )
    }

    /**
     * Cancela las comprobaciones del descanso visual.
     */
    fun cancel(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(PERIODIC_WORK_NAME)
        WorkManager.getInstance(context).cancelUniqueWork(IMMEDIATE_WORK_NAME)
    }
}
