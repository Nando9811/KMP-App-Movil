package com.mhealt.app.domain.model.mindfulness

/**
 * Momento del día en que encaja una tarea de mindfulness.
 *
 * - Mañana: de 5:00 a 11:59. Tareas que activan el cuerpo con suavidad.
 * - Tarde: de 12:00 a 18:59. Tareas para cortar la jornada y soltar tensión.
 * - Noche: de 19:00 a 4:59. Tareas tranquilas que preparan para descansar.
 *
 * @property label nombre que ve el usuario.
 * @since 0.16.0
 */
enum class DayMoment(val label: String) {
    /** De 5:00 a 11:59. */
    MANANA("Mañana"),

    /** De 12:00 a 18:59. */
    TARDE("Tarde"),

    /** De 19:00 a 4:59. */
    NOCHE("Noche");

    /** Funciones de apoyo de [DayMoment]. */
    companion object {
        /**
         * Momento del día de una hora.
         *
         * @param hour hora de 0 a 23.
         */
        fun fromHour(hour: Int): DayMoment = when (hour) {
            in 5..11 -> MANANA
            in 12..18 -> TARDE
            else -> NOCHE
        }
    }
}
