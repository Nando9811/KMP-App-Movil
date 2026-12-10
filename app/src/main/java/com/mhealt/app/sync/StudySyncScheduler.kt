package com.mhealt.app.sync

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit

/**
 * Programa la subida de la analítica de uso dos veces al día, hacia las 12:05 y las 00:05
 * (0.13.0), con [StudySyncWorker].
 *
 * Es un trabajo periódico de 12 horas que empieza en la próxima de esas horas. Android puede
 * retrasarlo si el celular está en reposo o sin internet; en ese caso se sube en cuanto se pueda.
 * Reemplaza a la sincronización anterior del uso diario (cada 12 horas desde la instalación y
 * al abrir la app).
 *
 * @since 0.13.0
 */
object StudySyncScheduler {

    private const val WORK_NAME = "mhealt_study_sync_twice_daily"
    private val LEGACY_WORK = listOf("mhealt_daily_usage_sync", "mhealt_daily_usage_sync_now")

    /** Horas de subida: unos minutos después del mediodía y de la medianoche. */
    private val SLOTS = listOf(LocalTime.of(0, 5), LocalTime.of(12, 5))

    /**
     * Programa la subida si no estaba programada.
     *
     * @param context contexto de la app.
     */
    fun schedule(context: Context) {
        val workManager = WorkManager.getInstance(context)
        LEGACY_WORK.forEach(workManager::cancelUniqueWork)

        val request = PeriodicWorkRequestBuilder<StudySyncWorker>(12, TimeUnit.HOURS)
            .setInitialDelay(delayToNextSlot(LocalDateTime.now()).toMinutes(), TimeUnit.MINUTES)
            .setConstraints(
                Constraints.Builder().setRequiredNetworkType(NetworkType.NOT_REQUIRED).build()
            )
            .build()

        workManager.enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    /**
     * Tiempo hasta la próxima hora de subida.
     *
     * @param now momento actual.
     */
    fun delayToNextSlot(now: LocalDateTime): Duration {
        val next = SLOTS
            .map { now.toLocalDate().atTime(it) }
            .plus(now.toLocalDate().plusDays(1).atTime(SLOTS.first()))
            .first { it.isAfter(now) }
        return Duration.between(now, next)
    }
}
