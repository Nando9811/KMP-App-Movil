package com.mhealt.app.domain.model

/**
 * Resultado de cambiar una tarea del día por otra de la misma dificultad.
 *
 * @since 0.8.0
 */
sealed class TaskSwapResult {
    /**
     * El cambio se guardó.
     *
     * @property tasks Nueva lista de las 5 tareas del día.
     * @property newTask Tarea que entró en lugar de la anterior.
     */
    data class Swapped(val tasks: List<ActivityTask>, val newTask: ActivityTask) : TaskSwapResult()
    /**
     * No se puede cambiar: esa posición ya se cambió hoy, la tarea ya está realizada o no hay otra disponible.
     */
    data object NotAllowed : TaskSwapResult()
    /** No se pudo guardar el cambio (sin conexión u otro error). */
    data object Error : TaskSwapResult()
}