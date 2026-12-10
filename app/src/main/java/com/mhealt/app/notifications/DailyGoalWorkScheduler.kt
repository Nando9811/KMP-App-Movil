
package com.mhealt.app.notifications

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

/**
 * Programa las comprobaciones inmediatas y periódicas
 * del objetivo diario de uso mediante WorkManager.
 *
 * @since 0.3.0
 */
object DailyGoalWorkScheduler {

    private const val WORK_NAME = "mhealt_daily_goal_check"
    private const val IMMEDIATE_WORK_NAME = "mhealt_daily_goal_immediate_check"

    /**
     * Programa una comprobación inmediata y otra cada 15 minutos (el mínimo de WorkManager).
     *
     * Si ya estaban programadas, se conservan.
     *
     * @param context contexto de la app.
     */
    fun schedule(context: Context) {

        val workManager = WorkManager.getInstance(context)

        val immediateRequest =
            OneTimeWorkRequestBuilder<DailyGoalWorker>()
                .build()

        workManager.enqueueUniqueWork(
            IMMEDIATE_WORK_NAME,
            ExistingWorkPolicy.KEEP,
            immediateRequest
        )

        val periodicRequest =
            PeriodicWorkRequestBuilder<DailyGoalWorker>(
                15,
                TimeUnit.MINUTES
            ).build()

        workManager.enqueueUniquePeriodicWork(
            WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            periodicRequest
        )
    }

    /**
     * Pide una comprobación inmediata, por ejemplo al cambiar el límite diario.
     *
     * Reemplaza la comprobación inmediata pendiente, si había una.
     *
     * @param context contexto de la app.
     */
    fun checkNow(context: Context) {

        val immediateRequest =
            OneTimeWorkRequestBuilder<DailyGoalWorker>()
                .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            IMMEDIATE_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            immediateRequest
        )
    }
}
