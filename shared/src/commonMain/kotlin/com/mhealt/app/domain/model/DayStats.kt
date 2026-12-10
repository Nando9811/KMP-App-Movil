package com.mhealt.app.domain.model

import java.time.LocalDate

/**
 * Datos de un día para el Resumen de Progreso.
 *
 * @property date Día.
 * @property usageMinutes Minutos de uso; null si ese día no hay registros.
 * @property screenActivations Veces que se encendió la pantalla; null si no hay registros.
 *
 * @since 0.9.0
 */
data class DayStats(
    val date: LocalDate,
    val usageMinutes: Int?,
    val screenActivations: Int?,
    /** Tareas, pausas y tareas personales registradas ese día. */
    val activities: Int,
    /** Puntos ganados ese día (incluye el bono de límite). */
    val points: Int,
    /** Límite que regía ese día, en minutos; `null` si no se conoce (0.13.0). */
    val limitMinutes: Int? = null
) {
    /** true si hay registros de uso para ese día. */
    val hasUsage: Boolean
        get() = usageMinutes != null
}

/**
 * Totales de un período (un día o una semana) para el Resumen de Progreso.
 *
 * Lo calcula `SummarizePeriodUseCase`.
 *
 * @property totalMinutes Minutos de uso sumados de los días con registros.
 * @property screenActivations Encendidos de pantalla sumados.
 * @property activities Actividades registradas en el período.
 * @property points Puntos ganados en el período.
 * @property daysWithUsage Días del período que tienen registros de uso.
 * @property daysWithinLimit Días cuyo uso no pasó del límite diario.
 * @property totalDays Días del período (1 o 7).
 */
data class PeriodSummary(
    val totalMinutes: Int,
    /** Promedio solo de los días con registros de uso. */
    val averageMinutes: Int,
    val screenActivations: Int,
    val activities: Int,
    val points: Int,
    val daysWithUsage: Int,
    val daysWithinLimit: Int,
    val totalDays: Int
)

/**
 * Estado del uso de un día frente al límite diario.
 *
 * Usa los mismos umbrales que [PetMood]: por debajo del 80 % es cómodo, hasta el
 * 100 % es justo y por encima está superado.
 *
 * @property label Texto que se muestra en el Resumen.
 */
enum class GoalStatus(val label: String) {
    /** Uso por debajo del 80 % del límite. */
    COMFORTABLE("Cómodo"),
    /** Uso entre el 80 % y el 100 % del límite. */
    TIGHT("Justo"),
    /** Uso por encima del límite. */
    EXCEEDED("Superado"),
    /** No hay registros de uso o no hay límite. */
    NO_DATA("Sin datos");

    /** Constantes y funciones de apoyo de [GoalStatus]. */
    companion object {
        /**
         * Calcula el estado de un día.
         *
         * @param usageMinutes Minutos de uso; null si no hay registros.
         * @param limitMinutes Límite diario en minutos.
         * @return [NO_DATA] si no hay uso o el límite no es válido.
         */
        fun from(usageMinutes: Int?, limitMinutes: Int): GoalStatus {
            if (usageMinutes == null || limitMinutes <= 0) return NO_DATA
            val ratio = usageMinutes.toFloat() / limitMinutes
            return when {
                ratio < PetMood.COMFORTABLE_RATIO -> COMFORTABLE
                ratio <= 1f -> TIGHT
                else -> EXCEEDED
            }
        }
    }
}