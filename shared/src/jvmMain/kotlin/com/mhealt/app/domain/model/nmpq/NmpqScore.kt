package com.mhealt.app.domain.model.nmpq

/**
 * Nivel orientativo de nomofobia según el puntaje total del NMP-Q.
 *
 * @property label nombre del nivel para el análisis interno.
 * @since 0.10.0
 */
enum class NmpqLevel(val label: String) {
    /** Total de 20 o menos. */
    AUSENCIA("Ausencia de nomofobia"),
    /** Total de 21 a 59. */
    LEVE("Nomofobia leve"),
    /** Total de 60 a 99. */
    MODERADA("Nomofobia moderada"),
    /** Total de 100 o más. */
    GRAVE("Nomofobia grave");

    /** Constantes y funciones de apoyo de [NmpqLevel]. */
    companion object {
        /**
         * Nivel que corresponde a un puntaje total.
         *
         * @param total suma de las 20 respuestas (20 a 140).
         */
        fun fromTotal(total: Int): NmpqLevel = when {
            total <= 20 -> AUSENCIA
            total <= 59 -> LEVE
            total <= 99 -> MODERADA
            else -> GRAVE
        }
    }
}

/**
 * Puntuación del NMP-Q según la hoja de puntuación del instrumento.
 * - Puntaje por dimensión (suma de sus ítems) y total (20 a 140).
 * - Nivel orientativo (Yildirim, 2014; Yildirim y Correia, 2015).
 * El resultado es orientativo, no un diagnóstico clínico. El usuario no lo ve:
 * es solo para el análisis interno.
 *
 * @since 0.10.0
 */
data class NmpqScore(
    /** Puntaje de cada dimensión (suma de sus ítems). */
    val dimensionScores: Map<NmpqDimension, Int>,
    /** Puntaje total, de 20 a 140. */
    val total: Int,
    /** Nivel orientativo según el total. */
    val level: NmpqLevel
) {
    /** Constantes y funciones de apoyo de [NmpqScore]. */
    companion object {
        /**
         * Diferencia mínima entre inicial y final para considerar un cambio fiable
         * (Jacobson y Truax, 1991). Puede ajustarse con datos propios.
         */
        const val RELIABLE_CHANGE = 16

        /**
         * Calcula la puntuación a partir de las respuestas.
         *
         * @param answers 20 respuestas de 1 a 7; `answers[i]` es la respuesta del ítem `i + 1`.
         * @return puntajes por dimensión, total y nivel.
         */
        fun from(answers: List<Int>): NmpqScore {
            val byDimension = NmpqDimension.entries.associateWith { dimension ->
                NmpqCatalog.questions
                    .filter { it.dimension == dimension }
                    .sumOf { answers[it.number - 1] }
            }
            val total = answers.sum()
            return NmpqScore(byDimension, total, NmpqLevel.fromTotal(total))
        }
    }
}