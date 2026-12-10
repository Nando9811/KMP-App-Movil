package com.mhealt.app.domain.usecase

import com.mhealt.app.domain.model.DayStats
import com.mhealt.app.domain.model.PeriodSummary

/**
 * Suma los datos de varios días (un día o una semana) para el Resumen.
 * Un día está "dentro del objetivo" si su uso no pasa del límite diario.
 *
 * @since 0.9.0
 */
object SummarizePeriodUseCase {

    /**
     * Resume un periodo de días (por ejemplo, una semana).
     *
     * El promedio y los días dentro del límite solo cuentan los días con datos de uso.
     *
     * @param days días del periodo.
     * @param limitMinutes límite con el que se compara un día que no trae el suyo ([DayStats.limitMinutes]).
     * @return totales, promedio y días dentro del límite.
     */
    fun summarize(days: List<DayStats>, limitMinutes: Int): PeriodSummary {
        val withUsage = days.filter { it.hasUsage }
        val totalMinutes = withUsage.sumOf { it.usageMinutes ?: 0 }

        return PeriodSummary(
            totalMinutes = totalMinutes,
            averageMinutes = if (withUsage.isEmpty()) 0 else totalMinutes / withUsage.size,
            screenActivations = withUsage.sumOf { it.screenActivations ?: 0 },
            activities = days.sumOf { it.activities },
            points = days.sumOf { it.points },
            daysWithUsage = withUsage.size,
            daysWithinLimit = withUsage.count { (it.usageMinutes ?: 0) <= (it.limitMinutes ?: limitMinutes) },
            totalDays = days.size
        )
    }
}