package com.mhealt.app.domain.model

/**
 * Nivel de dificultad de una actividad saludable y los puntos que otorga.
 *
 * @property points Puntos que se ganan al completar una actividad de este nivel.
 *
 * @since 0.5.0
 */
enum class ActivityDifficulty(val points: Int) {
    /** Actividad breve: 5 puntos. */
    EASY(5),
    /** Actividad de esfuerzo medio: 10 puntos. */
    MEDIUM(10),
    /** Reto de mayor duración: 20 puntos. */
    HARD(20)
}