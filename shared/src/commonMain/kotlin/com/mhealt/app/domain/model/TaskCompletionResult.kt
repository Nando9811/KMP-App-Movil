package com.mhealt.app.domain.model

/**
 * Resultado de registrar una tarea del catálogo o una pausa saludable.
 *
 * @since 0.8.0
 */
sealed class TaskCompletionResult {
    /**
     * La actividad se registró.
     *
     * @property awardedPoints Puntos sumados; puede ser 0 por el tope diario o, en pausas, si ya se usaron las 3 pausas con puntos.
     * @property capReached true si con esta actividad se alcanzó el tope de puntos del día.
     * @property pauseLimitReached Solo en pausas: true si ya no daba puntos por pasar de 3 pausas.
     */
    data class Completed(
        val awardedPoints: Int,
        val capReached: Boolean,
        val pauseLimitReached: Boolean = false
    ) : TaskCompletionResult()

    /** La tarea ya estaba registrada hoy; no suma de nuevo. */
    data object AlreadyDone : TaskCompletionResult()
    /**
     * No se pudo guardar (sin conexión, sin sesión u otro error).
     *
     * @property message Descripción del error.
     */
    data class Error(val message: String) : TaskCompletionResult()
}
