package com.mhealt.app.notifications

import android.content.Intent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Tarea de mindfulness que el usuario abrió tocando el aviso (0.16.0).
 *
 * `MainActivity` la anota al recibir el intent; la navegación abre el módulo de
 * mindfulness y la pantalla muestra el detalle de esa tarea y luego la borra con [consume].
 *
 * @since 0.16.0
 */
object MindfulnessLaunch {

    /** Extra del intent con el id de la tarea sugerida. */
    const val EXTRA_TASK_ID = "com.mhealt.app.MINDFULNESS_TASK_ID"

    private val pending = MutableStateFlow<Int?>(null)

    /** Id de la tarea por abrir, o `null`. */
    val pendingTaskId: StateFlow<Int?> = pending.asStateFlow()

    /** Si el intent viene del aviso de mindfulness, anota la tarea y quita el extra. */
    fun handle(intent: Intent?) {
        val id = intent?.getIntExtra(EXTRA_TASK_ID, -1) ?: -1
        if (id >= 0) {
            pending.value = id
            intent?.removeExtra(EXTRA_TASK_ID)
        }
    }

    /** Marca la tarea como ya abierta. */
    fun consume() {
        pending.value = null
    }
}
