package com.mhealt.app.domain.model

/**
 * Resumen diario del uso del smartphone de un usuario.
 * Solo guarda totales (sin nombres de otras aplicaciones) para proteger
 * la privacidad; de las apps solo se registra el uso de Equilibria.
 * Se guarda en la base de datos local en users/{uid}/dailyUsage/{date}.
 *
 * @since 0.8.0
 */
data class DailyUsageSummary(
    /** Fecha del día en formato yyyy-MM-dd (también es el ID del documento). */
    val date: String,
    /** Tiempo total de uso del teléfono en minutos. */
    val totalMinutes: Int,
    /** Veces que se activó la pantalla. */
    val screenActivations: Int,
    /** Minutos por franja: madrugada, manana, tarde y noche. */
    val minutesByPeriod: Map<String, Int>,
    /** Minutos de uso de Equilibria. */
    val equilibriaMinutes: Int,
    /** Veces que se abrió Equilibria. */
    val equilibriaOpens: Int
)
