package com.mhealt.app.domain.model

/**
 * Bono otorgado por cumplir el límite diario en un día ya terminado.
 *
 * @property usageMinutes Minutos de uso de ese día.
 * @property limitMinutes Límite diario con el que se comparó.
 *
 * @since 0.8.0
 */
data class LimitBonus(
    /** Día que se premió, en formato `yyyy-MM-dd`. */
    val date: String,
    val usageMinutes: Int,
    val limitMinutes: Int,
    /** Puntos que realmente se sumaron; pueden ser menos de 20 por el tope diario. */
    val awardedPoints: Int
)