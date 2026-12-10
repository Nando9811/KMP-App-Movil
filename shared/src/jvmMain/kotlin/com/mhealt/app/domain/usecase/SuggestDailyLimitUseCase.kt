package com.mhealt.app.domain.usecase

import com.mhealt.app.domain.model.nmpq.LimitSuggestion
import com.mhealt.app.domain.model.nmpq.NmpqLevel
import com.mhealt.app.domain.repository.DailyUsageSource
import kotlin.math.roundToInt

/**
 * Calcula el límite diario sugerido.
 * 1. Línea base: promedio de los días con uso entre los últimos 7 que guarda Android.
 * 2. Se reduce un porcentaje según el nivel orientativo del NMP-Q.
 * 3. Se redondea a 15 minutos, con un mínimo de 1 hora.
 * Devuelve null si no hay registros de uso (no se sugiere nada).
 *
 * @since 0.10.0
 */
class SuggestDailyLimitUseCase(
    private val dailyUsageSource: DailyUsageSource
) {

    /**
     * Sugiere un límite diario a partir del uso real y del nivel del NMP-Q.
     *
     * La línea base es el promedio de los últimos 7 días terminados con registros. Se le resta el porcentaje del nivel, se redondea a 15 minutos y nunca baja de 60.
     *
     * @param level nivel orientativo del NMP-Q inicial.
     * @return la sugerencia, o `null` si no hay registros de uso.
     */
    operator fun invoke(level: NmpqLevel): LimitSuggestion? {
        val days = (1..BASELINE_DAYS).mapNotNull { dailyUsageSource.getSummary(it) }
        if (days.isEmpty()) return null

        val baseline = days.sumOf { it.totalMinutes } / days.size
        val reduction = LimitSuggestion.reductionFor(level)
        val reduced = baseline * (100 - reduction) / 100f

        val rounded = (reduced / LimitSuggestion.ROUND_TO_MINUTES).roundToInt() *
                LimitSuggestion.ROUND_TO_MINUTES

        return LimitSuggestion(
            baselineMinutes = baseline,
            baselineDays = days.size,
            reductionPercent = reduction,
            suggestedMinutes = rounded.coerceAtLeast(LimitSuggestion.MIN_SUGGESTED_MINUTES)
        )
    }

    private companion object {
        const val BASELINE_DAYS = 7
    }
}