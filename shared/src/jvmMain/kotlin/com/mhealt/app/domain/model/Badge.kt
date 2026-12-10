package com.mhealt.app.domain.model

/**
 * Las 14 insignias de la app. Las dos últimas (0.13.0) desbloquean al gato y al perro.
 *
 * Cada insignia se gana una sola vez y nunca se quita. Las condiciones se revisan
 * en `CheckBadgesUseCase`, salvo *Reto superado* (`WeeklyChallengeUseCase`) y
 * *Mira cuánto avanzaste* (`SubmitQuestionnaireUseCase`)
 * y *Semana perfecta* (`WeeklyChallengeUseCase`).
 *
 * @property number Orden en que se muestra (1 a 14).
 * @property title Nombre visible.
 * @property requirement Qué hay que hacer para ganarla, tal como lo ve el usuario.
 * @property isAvailable false si su condición depende de algo que la app aún no tiene; se muestra bloqueada. Hoy todas están disponibles.
 *
 * @since 0.8.0
 */
enum class Badge(
    val number: Int,
    val title: String,
    val requirement: String,
    val isAvailable: Boolean = true
) {
    PRIMER_PASO(1, "Primer paso", "Completa tu primera tarea o pausa"),
    PRIMERA_META(2, "Primera meta", "Cumple tu límite diario por primera vez"),
    RESPIRA_HONDO(3, "Respira hondo", "Completa 5 respiraciones o tareas de respiración"),
    PAUSA_ACTIVA(4, "Pausa activa", "Completa 10 pausas saludables"),
    MANANA_TRANQUILA(5, "Mañana tranquila", "Usa el celular menos de 30 min entre 6 y 12 h"),
    NOCHE_DESCONECTADA(6, "Noche desconectada", "No uses el celular entre 0 y 6 h"),
    ENFOCADO(7, "Enfocado", "Completa una tarea difícil"),
    SEMANA_CONSTANTE(8, "Semana constante", "Llega a una racha de 7 días"),
    MENTE_EN_CALMA(9, "Mente en calma", "Completa 10 tareas de mindfulness"),
    RETO_SUPERADO(10, "Reto superado", "Cumple tu límite 5 de 7 días en una semana"),
    IMPARABLE(11, "Imparable", "Llega a una racha de 10 días"),
    MIRA_CUANTO_AVANZASTE(12, "Mira cuánto avanzaste", "Responde el cuestionario final"),

    /** Desbloquea al gato (0.13.0). */
    SEMANA_PERFECTA(13, "Semana perfecta", "Cumple tu límite los 7 días de una semana del reto"),

    /** Desbloquea al perro (0.13.0). */
    CUERPO_Y_MENTE(14, "Cuerpo y mente", "Haz una pausa y una respiración guiada cada día de una semana (lun–dom)");

    /**
     * ID del documento en la base de datos local (`users/{uid}/badges/{id}`); es el nombre de la constante, por ejemplo `PRIMER_PASO`.
     */
    val id: String
        get() = name

    /** Constantes y funciones de apoyo de [Badge]. */
    companion object {
        /**
         * Devuelve la insignia con ese [id], o null si no existe (por ejemplo, un documento antiguo).
         */
        fun fromId(id: String): Badge? = entries.firstOrNull { it.name == id }
    }
}

/**
 * Insignia ya ganada por el usuario.
 *
 * @property badge Insignia ganada.
 * @property unlockedAt Momento en que se ganó, en milisegundos; null mientras la base de datos local asigna la hora del servidor.
 */
data class EarnedBadge(
    val badge: Badge,
    val unlockedAt: Long?
)