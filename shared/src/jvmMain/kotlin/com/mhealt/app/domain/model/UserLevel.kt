package com.mhealt.app.domain.model

/**
 * Niveles del usuario según los puntos acumulados.
 *
 * Los umbrales están pensados para un uso de 2 a 3 semanas: con unos 60
 * puntos diarios se llega al nivel 7 en 2 semanas y al 8 en 3. El nivel nunca
 * baja, porque los puntos acumulados nunca se restan.
 *
 * @property number Número del nivel (1 a 8).
 * @property title Nombre visible del nivel.
 * @property minPoints Puntos acumulados necesarios para alcanzarlo.
 *
 * @since 0.8.0
 */
enum class UserLevel(
    val number: Int,
    val title: String,
    val minPoints: Int
) {
    PRINCIPIANTE(1, "Principiante", 0),
    APRENDIZ(2, "Aprendiz", 60),
    EXPLORADOR(3, "Explorador", 150),
    CONSTANTE(4, "Constante", 270),
    EQUILIBRADO(5, "Equilibrado", 420),
    CONSCIENTE(6, "Consciente", 600),
    SERENO(7, "Sereno", 800),
    MAESTRO_ZEN(8, "Maestro zen", 1000);

    /** Siguiente nivel, o null si ya es el último. */
    val next: UserLevel?
        get() = entries.getOrNull(ordinal + 1)

    /** Constantes y funciones de apoyo de [UserLevel]. */
    companion object {
        /**
         * Devuelve el mayor nivel cuyo umbral ya se alcanzó.
         *
         * @param totalPoints Puntos acumulados del usuario.
         */
        fun fromPoints(totalPoints: Int): UserLevel =
            entries.last { totalPoints >= it.minPoints }
    }
}

/**
 * Avance del usuario dentro de su nivel actual, para la barra de progreso.
 *
 * @property level Nivel actual.
 * @property totalPoints Puntos acumulados.
 */
data class LevelProgress(
    val level: UserLevel,
    val totalPoints: Int
) {
    /** true si ya está en el último nivel. */
    val isMaxLevel: Boolean
        get() = level.next == null

    /** Puntos que faltan para el siguiente nivel (0 en el último). */
    val pointsToNext: Int
        get() = level.next?.let { (it.minPoints - totalPoints).coerceAtLeast(0) } ?: 0

    /** Fracción de 0 a 1 dentro del nivel actual (1 en el último). */
    val fraction: Float
        get() {
            val next = level.next ?: return 1f
            val span = next.minPoints - level.minPoints
            return ((totalPoints - level.minPoints).toFloat() / span).coerceIn(0f, 1f)
        }

    /** Constantes y funciones de apoyo de [LevelProgress]. */
    companion object {
        /** Crea el avance a partir de los puntos acumulados. */
        fun from(totalPoints: Int): LevelProgress =
            LevelProgress(UserLevel.fromPoints(totalPoints), totalPoints)
    }
}