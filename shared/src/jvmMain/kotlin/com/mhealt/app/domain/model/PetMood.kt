package com.mhealt.app.domain.model

/**
 * Ánimo del erizo según el uso de hoy frente al límite diario.
 *
 * La regla está separada de la lógica de puntos, como pide el criterio:
 *
 * - [FELIZ]: uso por debajo del 80 % del límite.
 * - [NORMAL]: uso entre el 80 % y el 100 %.
 * - [PREOCUPADO]: faltan 30 minutos o menos para llegar al límite (0.13.0). Tiene
 *   prioridad sobre [FELIZ] y [NORMAL]. También es la cara del aviso de descanso visual.
 * - [TRISTE]: se llegó al límite o se superó.
 * - [CONFUNDIDO]: todavía no hay datos de uso de hoy (sin permiso, sin
 *   registros o si Android no respondió). Sin datos no es lo mismo que 0
 *   minutos, así que el erizo no se pone feliz por eso (0.13.0).
 *
 * @property label Nombre del ánimo que se muestra.
 * @property message Frase del erizo para ese ánimo.
 *
 * @since 0.8.0
 */
enum class PetMood(val label: String, val message: String) {
    /** Uso por debajo del 80 % del límite. */
    FELIZ(
        label = "Feliz",
        message = "Estoy tranquilo y contento. ¡Gracias por cuidarte!"
    ),
    /** Uso entre el 80 % y el 100 % del límite. */
    NORMAL(
        label = "Normal",
        message = "Estoy bien, pero vamos justos. Cuidemos el tiempo."
    ),
    /** Uso por encima del límite. */
    TRISTE(
        label = "Triste",
        message = "Me siento preocupado… ¿hacemos una pausa juntos?"
    ),
    /** Faltan 30 minutos o menos para el límite (0.13.0). */
    PREOCUPADO(
        label = "Preocupado",
        message = "¡Uy! Nos queda poquito tiempo hoy. ¿Lo cuidamos juntos?"
    ),
    /** Sin datos de uso de hoy (0.13.0). */
    CONFUNDIDO(
        label = "Confundido",
        message = "Mmm… todavía no sé cuánto has usado el celular hoy."
    );

    /** Constantes y funciones de apoyo de [PetMood]. */
    companion object {
        /** Fracción del límite por debajo de la cual el uso se considera cómodo (80 %). */
        const val COMFORTABLE_RATIO = 0.8f

        /** Minutos antes del límite en los que el erizo se preocupa (0.13.0). */
        const val WORRIED_MINUTES_LEFT = 30

        /**
         * Calcula el ánimo a partir del uso y del límite diario.
         *
         * @param usageMinutes Minutos de uso de hoy.
         * @param limitMinutes Límite diario en minutos.
         * @return [NORMAL] si el límite no es válido (0 o negativo).
         */
        fun fromUsage(usageMinutes: Int, limitMinutes: Int): PetMood {
            if (limitMinutes <= 0) return NORMAL
            val ratio = usageMinutes.toFloat() / limitMinutes
            return when {
                usageMinutes >= limitMinutes -> TRISTE
                limitMinutes - usageMinutes <= WORRIED_MINUTES_LEFT -> PREOCUPADO
                ratio < COMFORTABLE_RATIO -> FELIZ
                else -> NORMAL
            }
        }
    }
}
