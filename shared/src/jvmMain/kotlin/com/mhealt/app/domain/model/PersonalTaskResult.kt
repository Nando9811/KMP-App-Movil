package com.mhealt.app.domain.model

/**
 * Resultado de registrar una tarea personal.
 *
 * @since 0.8.0
 */
sealed class PersonalTaskResult {
    /**
     * La tarea se guardó.
     *
     * @property awardedPoints Puntos sumados; puede ser 0 si ya se llegó al tope diario.
     * @property capReached true si con esta tarea se alcanzó el tope de puntos del día.
     */
    data class Registered(val awardedPoints: Int, val capReached: Boolean) : PersonalTaskResult()
    /** Ya hay 3 tareas personales hoy; no se guardó. */
    data object LimitReached : PersonalTaskResult()
    /** El título está vacío o supera los 40 caracteres. */
    data object InvalidTitle : PersonalTaskResult()
    /** No se pudo guardar (sin conexión u otro error de la base de datos local). */
    data object Error : PersonalTaskResult()
}