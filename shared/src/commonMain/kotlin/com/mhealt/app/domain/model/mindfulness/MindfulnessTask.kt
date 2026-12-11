package com.mhealt.app.domain.model.mindfulness

/**
 * Tarea de mindfulness con movimiento ligero.
 *
 * @property id identificador único dentro de [MindfulnessCatalog].
 * @property category grupo al que pertenece.
 * @property title nombre corto (se ve en la tarjeta).
 * @property summary una frase con la idea de la tarea (se ve en el aviso).
 * @property steps instrucciones, paso a paso.
 * @property durationMinutes tiempo promedio que toma; es lo que dura la pantalla completa.
 * @property moments momentos del día en que conviene sugerirla.
 * @since 0.16.0
 */
data class MindfulnessTask(
    val id: Int,
    val category: MindfulnessCategory,
    val title: String,
    val summary: String,
    val steps: List<String>,
    val durationMinutes: Int,
    val moments: Set<DayMoment>
) {
    /** Instrucciones numeradas en un solo texto ("1. …\n2. …"). */
    val instructionText: String
        get() = steps.mapIndexed { index, step -> "${index + 1}. $step" }.joinToString("\n")
}
