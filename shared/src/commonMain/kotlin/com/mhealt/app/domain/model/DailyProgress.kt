package com.mhealt.app.domain.model

/**
 * Progreso del usuario en un día.
 * Se guarda en users/{uid}/dailyProgress/{yyyy-MM-dd}.
 * Los puntos del día tienen un tope y nunca se restan.
 *
 * @since 0.8.0
 */
data class DailyProgress(
    /** Día en formato `yyyy-MM-dd`. */
    val date: String,
    /** Puntos ganados ese día, de 0 a [MAX_DAILY_POINTS]. */
    val points: Int = 0,
    /** IDs del catálogo de las tareas realizadas ese día. */
    val completedTaskIds: Set<Int> = emptySet(),
    /** Pausas saludables completadas hoy (con o sin puntos). */
    val pauses: Int = 0,
    /** Tareas del día guardadas después de un cambio (vacío = selección automática). */
    val taskIds: List<Int> = emptyList(),
    /** Posiciones (0 a 4) de las tareas que ya se cambiaron hoy. */
    val swappedSlots: Set<Int> = emptySet(),
    /** Títulos de las tareas personales registradas hoy, en orden. */
    val personalTaskTitles: List<String> = emptyList(),
    /** true si ese día el uso total quedó dentro del límite diario. */
    val limitMet: Boolean = false
) {
    /** Puntos que aún se pueden ganar hoy antes del tope. */
    val remainingPoints: Int
        get() = (MAX_DAILY_POINTS - points).coerceAtLeast(0)

    /** true si ya se llegó al tope de puntos del día. */
    val isCapReached: Boolean
        get() = points >= MAX_DAILY_POINTS

    /** Tareas personales que aún se pueden registrar hoy. */
    val remainingPersonalTasks: Int
        get() = (MAX_PERSONAL_TASKS - personalTaskTitles.size).coerceAtLeast(0)

    /** Reglas de puntos del día. */
    companion object {
        /** Tope de puntos por día. Evita acumular puntos sin límite. */
        const val MAX_DAILY_POINTS = 100

        /**
         * Puntos de una pausa según su duración: 1 y 3 min dan 1 pt, 5 min dan 3 pts y 10 min dan 5 pts.
         *
         * @param durationMinutes duración elegida, en minutos.
         * @return puntos base de esa pausa.
         * @since 0.13.0
         */
        fun pausePointsFor(durationMinutes: Int): Int = when {
            durationMinutes >= 10 -> 5
            durationMinutes >= 5 -> 3
            durationMinutes >= 1 -> 1
            else -> 0
        }

        /**
         * Puntos por la primera respiración guiada completada en el día; las siguientes se registran con 0 puntos.
         *
         * @since 0.13.0
         */
        const val BREATHING_POINTS = 5

        /** Pausas del día que dan puntos; las siguientes se registran con 0 puntos. */
        const val MAX_PAID_PAUSES = 3

        /** Máximo de tareas personales por día. */
        const val MAX_PERSONAL_TASKS = 3
        /** Largo máximo del título de una tarea personal. */
        const val PERSONAL_TITLE_MAX_LENGTH = 40

        /** Bono por terminar un día dentro del límite diario. Se otorga al día siguiente. */
        const val LIMIT_BONUS_POINTS = 20
    }
}