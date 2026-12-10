package com.mhealt.app.domain.usecase

import com.mhealt.app.domain.model.ActivityRecord
import com.mhealt.app.domain.model.DayStats
import com.mhealt.app.domain.repository.BadgeRepository
import com.mhealt.app.domain.repository.DailyUsageRepository
import com.mhealt.app.domain.repository.DailyUsageSource
import java.time.LocalDate

/**
 * Arma los datos de los últimos días para el Resumen.
 * - Hoy: uso tomado del celular (el día aún no termina).
 * - Días anteriores: dailyUsage de la base de datos local; si falta, se toma del celular.
 * - Actividades y puntos: de users/{uid}/activities.
 * Devuelve los días del más antiguo al más reciente (hoy al final).
 *
 * @since 0.9.0
 */
class GetUsageHistoryUseCase(
    private val dailyUsageRepository: DailyUsageRepository,
    private val badgeRepository: BadgeRepository,
    private val dailyUsageSource: DailyUsageSource
) {

    /**
     * Uso, actividades y puntos de cada día de los últimos [days] días.
     *
     * Para hoy se prefiere el dato del celular; para los días cerrados, el de la base de datos local. Si un día no tiene datos de uso, sus minutos y encendidos quedan en `null`.
     *
     * @param uid ID del usuario.
     * @param days cantidad de días, terminando hoy.
     * @return un [com.mhealt.app.domain.model.DayStats] por día, del más antiguo a hoy.
     */
    suspend operator fun invoke(uid: String, days: Int = DAYS_TO_LOAD): List<DayStats> {
        val today = LocalDate.now()
        val firstDay = today.minusDays((days - 1).toLong())

        // Uso guardado en la base de datos local.
        val stored = dailyUsageRepository
            .getSummaries(uid, firstDay.toString(), today.toString())
            .associateBy { it.date }

        // Uso del celular para hoy y los días recientes (Android guarda pocos días).
        val fromDevice = (0..DEVICE_DAYS)
            .mapNotNull { dailyUsageSource.getSummary(it) }
            .associateBy { it.date }

        // Actividades y puntos por día.
        val records = badgeRepository.getActivityRecords(uid)
        val activitiesByDate = records
            .filter { it.type in ACTIVITY_TYPES }
            .groupingBy { it.date }
            .eachCount()
        val pointsByDate = records
            .groupBy { it.date }
            .mapValues { (_, dayRecords) -> dayRecords.sumOf { it.pointsAwarded } }

        return (0 until days).map { index ->
            val date = firstDay.plusDays(index.toLong())
            val key = date.toString()

            // Hoy manda el celular; los días cerrados, la base de datos local.
            val usage = if (date == today) fromDevice[key] ?: stored[key]
            else stored[key] ?: fromDevice[key]

            DayStats(
                date = date,
                usageMinutes = usage?.totalMinutes,
                screenActivations = usage?.screenActivations,
                activities = activitiesByDate[key] ?: 0,
                points = pointsByDate[key] ?: 0
            )
        }
    }

    /** Constantes y funciones de apoyo de [GetUsageHistoryUseCase]. */
    companion object {
        /**
         * Días que se cargan por defecto: 4 semanas, suficiente para 2 a 3 semanas de uso.
         */
        const val DAYS_TO_LOAD = 28
        private const val DEVICE_DAYS = 5

        private val ACTIVITY_TYPES = setOf(
            ActivityRecord.TYPE_TASK,
            ActivityRecord.TYPE_PAUSE,
            ActivityRecord.TYPE_BREATHING,
            ActivityRecord.TYPE_PERSONAL
        )
    }
}