package com.mhealt.app.domain.model

/**
 * Actividad saludable del catálogo, sin usar el celular.
 *
 * @property id Identificador único dentro del catálogo; se guarda en la base de datos local.
 * @property category Categoría, `Mindfulness` o `Habilidades blandas`.
 * @property difficulty Dificultad; determina los puntos.
 * @property title Título corto que se muestra en la tarjeta.
 * @property instruction Qué debe hacer el usuario.
 * @property durationMinutes Duración aproximada en minutos.
 *
 * @since 0.5.0
 */
data class ActivityTask(
    val id: Int,
    val category: String,
    val difficulty: ActivityDifficulty,
    val title: String,
    val instruction: String,
    val durationMinutes: Int
) {
    /** Puntos que otorga la actividad según su [difficulty]. */
    val points: Int
        get() = difficulty.points

    /**
     * true si la tarea pide escribir o anotar algo; en ese caso la app permite una nota que se guarda solo en el celular.
     */
    val requiresWriting: Boolean
        get() = WRITING_WORDS.containsMatchIn("$title $instruction")

    private companion object {
        /** "escribe", "anota", "apunta" y sus variantes. */
        val WRITING_WORDS = Regex("escrib|anot|apunt", RegexOption.IGNORE_CASE)
    }
}