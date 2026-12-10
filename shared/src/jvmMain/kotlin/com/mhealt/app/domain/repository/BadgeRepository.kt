package com.mhealt.app.domain.repository

import com.mhealt.app.domain.model.ActivityRecord
import com.mhealt.app.domain.model.Badge
import com.mhealt.app.domain.model.EarnedBadge

/**
 * Contrato para leer actividades e insignias y guardar insignias nuevas.
 *
 * @since 0.8.0
 */
interface BadgeRepository {

    /**
     * Todas las actividades registradas, de la más reciente a la más antigua.
     *
     * @param uid ID del usuario en Firebase.
     */
    suspend fun getActivityRecords(uid: String): List<ActivityRecord>

    /**
     * Insignias que el usuario ya ganó.
     *
     * @param uid ID del usuario en Firebase.
     */
    suspend fun getEarnedBadges(uid: String): List<EarnedBadge>

    /**
     * Guarda las insignias que todavía no existan.
     *
     * @param uid ID del usuario en Firebase.
     * @param badges insignias que el usuario cumple ahora.
     * @return solo las insignias que se crearon en esta llamada.
     */
    suspend fun unlockBadges(uid: String, badges: Set<Badge>): List<Badge>
}