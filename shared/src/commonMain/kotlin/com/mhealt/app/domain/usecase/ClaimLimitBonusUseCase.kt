package com.mhealt.app.domain.usecase

import com.mhealt.app.domain.model.LimitBonus
import com.mhealt.app.domain.repository.DailyUsageSource
import com.mhealt.app.domain.repository.ProgressRepository
import com.mhealt.app.domain.repository.UserProfileRepository
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Da +20 pts por cada día ya terminado en el que el uso total
 * quedó dentro del límite diario.
 * - Revisa ayer y anteayer, por si un día el usuario no abrió la app.
 * - No premia días anteriores a la creación de la cuenta.
 * - Cada día se premia una sola vez (la base de datos local lo garantiza con un ID único).
 * - Desde la 0.13.0 cada día se compara con el límite que regía ese día.
 *
 * @since 0.8.0
 */
class ClaimLimitBonusUseCase(
    private val progressRepository: ProgressRepository,
    private val userProfileRepository: UserProfileRepository,
    private val dailyUsageSource: DailyUsageSource
) {

    /**
     * Otorga el bono a cada día reciente en que el uso no superó el límite.
     *
     * Revisa los últimos [DAYS_TO_CHECK] días terminados, sin contar días anteriores a la creación de la cuenta. Cada día recibe el bono una sola vez.
     *
     * @param uid ID del usuario.
     * @param limitFor límite de cada día, en minutos; un día con límite 0 o menor no se premia.
     * @return bonos nuevos otorgados; vacía si no hubo.
     */
    suspend operator fun invoke(uid: String, limitFor: (LocalDate) -> Int): List<LimitBonus> {
        val zone = ZoneId.systemDefault()
        val accountStart = userProfileRepository.getProfile(uid)
            ?.createdAt
            ?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalDate() }
        // Sin fecha de creación no se premia ningún día anterior a hoy.
            ?: LocalDate.now(zone)

        val bonuses = mutableListOf<LimitBonus>()

        for (dayOffset in 1..DAYS_TO_CHECK) {
            val summary = dailyUsageSource.getSummary(dayOffset) ?: continue
            val date = LocalDate.parse(summary.date)

            if (date.isBefore(accountStart)) continue
            val limitMinutes = limitFor(date)
            if (limitMinutes <= 0 || summary.totalMinutes > limitMinutes) continue

            val awarded = progressRepository.claimLimitBonus(
                uid = uid,
                date = summary.date,
                limitMinutes = limitMinutes,
                usageMinutes = summary.totalMinutes
            ) ?: continue

            bonuses += LimitBonus(
                date = summary.date,
                usageMinutes = summary.totalMinutes,
                limitMinutes = limitMinutes,
                awardedPoints = awarded
            )
        }

        return bonuses
    }

    /** Constantes y funciones de apoyo de [ClaimLimitBonusUseCase]. */
    companion object {
        /** Días terminados (desde ayer hacia atrás) que se revisan. */
        const val DAYS_TO_CHECK = 5
    }
}