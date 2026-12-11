package com.mhealt.app.domain.usecase

import com.mhealt.app.domain.model.mindfulness.DayMoment
import com.mhealt.app.domain.model.mindfulness.MindfulnessCatalog
import com.mhealt.app.domain.model.mindfulness.MindfulnessTask
import kotlin.random.Random

/**
 * Elige al azar una tarea de mindfulness acorde a la hora del día.
 *
 * Solo considera las tareas marcadas para el momento de esa hora ([DayMoment.fromHour]):
 * por ejemplo, a las 9:00 puede salir el saludo al sol pero no la relajación antes de dormir.
 * Evita repetir la última tarea sugerida mientras haya otras disponibles.
 *
 * No usa `java.*`, así que funciona en cualquier destino de Kotlin.
 *
 * @param tasks tareas entre las que elegir; por defecto, todo [MindfulnessCatalog].
 * @param random fuente de azar (en las pruebas se pasa una con semilla).
 * @since 0.16.0
 */
class SuggestMindfulnessTaskUseCase(
    private val tasks: List<MindfulnessTask> = MindfulnessCatalog.tasks,
    private val random: Random = Random.Default
) {

    /**
     * @param hour hora actual, de 0 a 23.
     * @param excludeId id de la última tarea sugerida, para no repetirla; `null` si no hay.
     * @return la tarea elegida, o `null` si no hay ninguna para ese momento.
     */
    operator fun invoke(hour: Int, excludeId: Int? = null): MindfulnessTask? {
        val forMoment = tasks.filter { DayMoment.fromHour(hour) in it.moments }
        val candidates = forMoment.filter { it.id != excludeId }.ifEmpty { forMoment }
        return candidates.randomOrNull(random)
    }
}

/**
 * Reglas del recordatorio de mindfulness: cada cuánto se puede sugerir una tarea y en qué horas.
 *
 * @since 0.16.0
 */
object MindfulnessReminderRules {

    /** Opciones de frecuencia, en minutos. */
    val INTERVAL_OPTIONS: List<Int> = listOf(30, 60, 90, 120, 180, 240)

    /** Frecuencia por defecto: cada 2 horas. */
    const val DEFAULT_INTERVAL_MINUTES: Int = 120

    /** Primera hora del día en que se puede avisar (7:00). */
    const val FIRST_HOUR: Int = 7

    /** Hora desde la que ya no se avisa (22:00), para no interrumpir el descanso. */
    const val LAST_HOUR_EXCLUSIVE: Int = 22

    /**
     * `true` si toca sugerir una tarea.
     *
     * @param nowMillis hora actual, en milisegundos desde 1970.
     * @param hour hora actual del día, de 0 a 23.
     * @param lastSuggestedAtMillis cuándo se sugirió la última (o cuándo se activó el recordatorio); 0 si nunca.
     * @param intervalMinutes frecuencia elegida.
     */
    fun isDue(nowMillis: Long, hour: Int, lastSuggestedAtMillis: Long, intervalMinutes: Int): Boolean {
        if (hour !in FIRST_HOUR until LAST_HOUR_EXCLUSIVE) return false
        return nowMillis - lastSuggestedAtMillis >= intervalMinutes * 60_000L
    }
}
