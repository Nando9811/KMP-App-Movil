package com.mhealt.app.domain.usecase

import com.mhealt.app.domain.repository.AuthRepository
import com.mhealt.app.domain.repository.DailyUsageRepository
import com.mhealt.app.domain.repository.DailyUsageSource

/**
 * Guarda en la base de datos local el resumen de los últimos días ya terminados
 * (desde ayer hacia atrás) que todavía no estén guardados.
 * - Solo días completos: el día de hoy aún no termina.
 * - Un día ya guardado no se vuelve a escribir, así Android no puede
 *   reemplazarlo con datos incompletos cuando empieza a borrar registros viejos.
 * - Días sin registros en Android no se guardan.
 *
 * @since 0.8.0
 */
class SyncDailyUsageUseCase(
    private val authRepository: AuthRepository,
    private val dailyUsageRepository: DailyUsageRepository,
    private val dailyUsageSource: DailyUsageSource
) {
    /**
     * Guarda en la base de datos local los resúmenes de días recientes que todavía no estén guardados.
     *
     * Revisa los últimos [DAYS_TO_SYNC] días terminados. No hace nada si no hay sesión.
     *
     * @return cuántos días nuevos se guardaron.
     */
    suspend operator fun invoke(): Int {
        val user = authRepository.getCurrentUser() ?: return 0

        val summaries = (1..DAYS_TO_SYNC).mapNotNull { dayOffset ->
            dailyUsageSource.getSummary(dayOffset)
        }
        if (summaries.isEmpty()) return 0

        val storedDates = dailyUsageRepository.getStoredDates(
            uid = user.uid,
            dates = summaries.map { it.date }
        )

        val missing = summaries.filterNot { it.date in storedDates }
        dailyUsageRepository.saveSummaries(user.uid, missing)

        return missing.size
    }

    /** Constantes y funciones de apoyo de [SyncDailyUsageUseCase]. */
    companion object {
        /**
         * Días hacia atrás que se revisan. Android conserva pocos días de eventos y los más antiguos pueden estar incompletos.
         */
        const val DAYS_TO_SYNC = 5
    }
}
