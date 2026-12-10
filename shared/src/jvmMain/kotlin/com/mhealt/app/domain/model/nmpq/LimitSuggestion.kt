package com.mhealt.app.domain.model.nmpq

/**
 * Límite diario sugerido al terminar el NMP-Q inicial.
 * Se basa en el uso real (línea base) y se ajusta según el nivel orientativo
 * del NMP-Q. El usuario ve la sugerencia, pero nunca su nivel.
 *
 * @since 0.10.0
 */
data class LimitSuggestion(
    /** Promedio diario de uso de los últimos días (línea base), en minutos. */
    val baselineMinutes: Int,
    /** Días con registros de uso que se usaron para el promedio. */
    val baselineDays: Int,
    /** Reducción aplicada según el nivel (10, 15 o 20). */
    val reductionPercent: Int,
    /** Límite sugerido en minutos (múltiplo de 15, mínimo 60). */
    val suggestedMinutes: Int
) {
    /** Constantes y funciones de apoyo de [LimitSuggestion]. */
    companion object {
        /** El límite sugerido se redondea a un múltiplo de estos minutos. */
        const val ROUND_TO_MINUTES = 15
        /** Límite mínimo que se puede sugerir, en minutos. */
        const val MIN_SUGGESTED_MINUTES = 60

        /**
         * Porcentaje de reducción del uso según el nivel del NMP-Q.
         *
         * Ausencia o leve: 10 %. Moderada: 15 %. Grave: 20 %.
         *
         * @param level nivel orientativo del NMP-Q inicial.
         * @return porcentaje que se resta a la línea base.
         */
        fun reductionFor(level: NmpqLevel): Int = when (level) {
            NmpqLevel.AUSENCIA, NmpqLevel.LEVE -> 10
            NmpqLevel.MODERADA -> 15
            NmpqLevel.GRAVE -> 20
        }
    }
}