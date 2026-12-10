package com.mhealt.app.domain.model

/**
 * Actividad registrada en `users/{uid}/activities`.
 *
 * Se usa para revisar insignias, calcular la racha y mostrar el historial en
 * Progreso → Actividades.
 *
 * @since 0.8.0
 */
data class ActivityRecord(
    /** ID del documento, por ejemplo `2026-12-01_task_14` o `2026-12-01_limit`. */
    val id: String,
    /** Día de la actividad en formato `yyyy-MM-dd`. */
    val date: String,
    /** Tipo de actividad: [TYPE_TASK], [TYPE_PAUSE], [TYPE_PERSONAL], [TYPE_LIMIT] o [TYPE_BREATHING]. */
    val type: String,
    /**
     * Referencia según el tipo: ID del catálogo en tareas, número del día en pausas y tareas personales, 0 en el bono.
     */
    val refId: Int,
    /** Título que se muestra en el historial. */
    val title: String,
    /**
     * Nombre de [ActivityDifficulty] (`EASY`, `MEDIUM` o `HARD`) en tareas del catálogo y personales; null en pausas y bonos.
     */
    val difficulty: String?,
    /** Puntos que realmente se sumaron (pueden ser 0 por el tope diario). */
    val pointsAwarded: Int,
    /**
     * Momento del registro en milisegundos; null mientras la base de datos local asigna la hora del servidor.
     */
    val completedAt: Long?
) {
    /** Valores posibles de [type]. */
    companion object {
        /** Tarea del catálogo. */
        const val TYPE_TASK = "task"
        /** Pausa saludable. */
        const val TYPE_PAUSE = "pause"
        /** Tarea personal registrada por el usuario. */
        const val TYPE_PERSONAL = "personal"
        /** Bono por cumplir el límite diario. */
        const val TYPE_LIMIT = "limit"

        /**
         * Respiración guiada completada (solo la primera del día da puntos).
         *
         * @since 0.13.0
         */
        const val TYPE_BREATHING = "breathing"
    }
}