package com.mhealt.app.domain.repository

import com.mhealt.app.domain.model.DailyUsageSummary

/**
 * Define de dónde se obtiene el resumen diario de uso
 * (en la app, las estadísticas de Android), sin que el dominio
 * dependa directamente de las clases de Android.
 *
 * @since 0.8.0
 */
interface DailyUsageSource {

    /**
     * Resumen de uso de un día.
     *
     * @param dayOffset días hacia atrás: 0 = hoy, 1 = ayer.
     * @return el resumen, o `null` si no hay permiso de uso o Android no tiene registros de ese día.
     */
    fun getSummary(dayOffset: Int): DailyUsageSummary?

    /**
     * Solo los minutos de uso de un día; más liviano que [getSummary].
     *
     * @param dayOffset días hacia atrás: 0 = hoy, 1 = ayer.
     * @return los minutos, o `null` si no hay permiso o no hay registros de ese día.
     * @since 0.13.0
     */
    fun getTotalMinutes(dayOffset: Int): Int? = getSummary(dayOffset)?.totalMinutes
}
