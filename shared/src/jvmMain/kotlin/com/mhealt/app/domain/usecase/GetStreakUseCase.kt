package com.mhealt.app.domain.usecase

import com.mhealt.app.domain.model.ActivityRecord
import com.mhealt.app.domain.model.StreakInfo
import com.mhealt.app.domain.repository.BadgeRepository
import java.time.LocalDate

/**
 * Obtiene la racha actual a partir de las actividades guardadas.
 *
 * @since 0.8.0
 */
class GetStreakUseCase(
    private val badgeRepository: BadgeRepository
) {
    /**
     * Calcula la racha actual y la mejor racha del usuario.
     *
     * @param uid ID del usuario en Firebase.
     */
    suspend operator fun invoke(uid: String): StreakInfo {
        val records = badgeRepository.getActivityRecords(uid)
        return StreakCalculator.calculate(activeDaysOf(records), LocalDate.now())
    }

    /** Constantes y funciones de apoyo de [GetStreakUseCase]. */
    companion object {
        /**
         * Días en los que hubo alguna actividad que cuenta para la racha.
         *
         * Cuentan las tareas del día, pausas, tareas personales y bonos de límite. Se ignoran fechas mal formadas.
         *
         * @param records actividades del usuario.
         * @return días distintos con actividad.
         */
        fun activeDaysOf(records: List<ActivityRecord>): Set<LocalDate> =
            records
                .filter { it.type in STREAK_TYPES }
                .mapNotNull { runCatching { LocalDate.parse(it.date) }.getOrNull() }
                .toSet()

        private val STREAK_TYPES = setOf(
            ActivityRecord.TYPE_TASK,
            ActivityRecord.TYPE_PAUSE,
            ActivityRecord.TYPE_BREATHING,
            ActivityRecord.TYPE_PERSONAL,
            ActivityRecord.TYPE_LIMIT
        )
    }
}