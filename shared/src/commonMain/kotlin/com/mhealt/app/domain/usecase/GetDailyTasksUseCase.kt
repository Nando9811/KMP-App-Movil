package com.mhealt.app.domain.usecase

import com.mhealt.app.domain.model.ActivityDifficulty
import com.mhealt.app.domain.model.ActivityTask
import com.mhealt.app.domain.model.catalog.ActivityCatalog
import kotlin.random.Random

/**
 * Devuelve las 5 tareas del día: 2 fáciles, 2 medias y 1 difícil.
 * - Si el usuario ya cambió alguna tarea, se usa la lista guardada en la base de datos local.
 * - Si no, la selección depende del usuario y de la fecha: durante el día
 *   siempre salen las mismas tareas y cambian al día siguiente.
 *
 * @since 0.8.0
 */
class GetDailyTasksUseCase {

    /**
     * Tareas del día: [EASY_COUNT] fáciles, [MEDIUM_COUNT] medias y [HARD_COUNT] difícil.
     *
     * Si hay una lista guardada completa, se usa esa (incluye los cambios del usuario). Si no, se eligen al azar con una semilla fija por usuario y día, así la lista no cambia al volver a abrir la app.
     *
     * @param uid ID del usuario.
     * @param date día en formato `yyyy-MM-dd`.
     * @param savedTaskIds IDs guardados para ese día; vacía si no hay.
     * @return [TOTAL_TASKS] tareas del catálogo.
     */
    operator fun invoke(
        uid: String,
        date: String,
        savedTaskIds: List<Int> = emptyList()
    ): List<ActivityTask> {
        if (savedTaskIds.size == TOTAL_TASKS) {
            val saved = savedTaskIds.mapNotNull { ActivityCatalog.getById(it) }
            if (saved.size == TOTAL_TASKS) return saved
        }

        val random = Random("$uid|$date".hashCode())

        fun pick(difficulty: ActivityDifficulty, count: Int): List<ActivityTask> =
            ActivityCatalog.getByDifficulty(difficulty)
                .shuffled(random)
                .take(count)

        return pick(ActivityDifficulty.EASY, EASY_COUNT) +
                pick(ActivityDifficulty.MEDIUM, MEDIUM_COUNT) +
                pick(ActivityDifficulty.HARD, HARD_COUNT)
    }

    /** Constantes y funciones de apoyo de [GetDailyTasksUseCase]. */
    companion object {
        /** Tareas fáciles por día. */
        const val EASY_COUNT = 2
        /** Tareas de dificultad media por día. */
        const val MEDIUM_COUNT = 2
        /** Tareas difíciles por día. */
        const val HARD_COUNT = 1
        /** Total de tareas por día. */
        const val TOTAL_TASKS = EASY_COUNT + MEDIUM_COUNT + HARD_COUNT
    }
}