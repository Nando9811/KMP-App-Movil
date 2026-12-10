package com.mhealt.app.domain.model.catalog

import com.mhealt.app.domain.model.ActivityDifficulty
import com.mhealt.app.domain.model.ActivityTask

/**
 * Centraliza el catálogo de actividades saludables de MHealt.
 * Reúne las actividades fáciles, medias y difíciles en una única colección.
 * Permite consultar todas las actividades o filtrarlas por dificultad y categoría.
 *
 * @since 0.5.0
 */
object ActivityCatalog {

    /** Todas las actividades del catálogo: fáciles, luego medias y luego difíciles. */
    val activities: List<ActivityTask> =
        EasyActivities.activities +
                MediumActivities.activities +
                HardActivities.activities
    /** IDs que aparecen más de una vez en el catálogo. Debe estar vacía. */
    val duplicateIds: List<Int>
        get() = activities
            .groupingBy { it.id }
            .eachCount()
            .filter { it.value > 1 }
            .keys
            .toList()

    /** `true` si el catálogo tiene al menos 75 actividades y ningún ID repetido. */
    val isCatalogValid: Boolean
        get() = activities.size >= 75 && duplicateIds.isEmpty()
    /**
     * Actividades de una dificultad.
     *
     * @param difficulty dificultad buscada.
     * @return actividades de esa dificultad, en el orden del catálogo.
     */
    fun getByDifficulty(
        difficulty: ActivityDifficulty
    ): List<ActivityTask> {
        return activities.filter { it.difficulty == difficulty }
    }

    /**
     * Actividades de una categoría, sin distinguir mayúsculas.
     *
     * @param category nombre de la categoría, por ejemplo `Mindfulness`.
     * @return actividades de esa categoría; vacía si no hay ninguna.
     */
    fun getByCategory(category: String): List<ActivityTask> {
        return activities.filter {
            it.category.equals(category, ignoreCase = true)
        }
    }

    /**
     * Busca una actividad por su ID.
     *
     * @param id identificador de la actividad.
     * @return la actividad, o `null` si no existe.
     */
    fun getById(id: Int): ActivityTask? {
        return activities.find { it.id == id }
    }

    /** Cantidad total de actividades del catálogo. */
    fun getTotalActivities(): Int {
        return activities.size
    }
}