package com.mhealt.app.domain.model.nmpq

import java.util.concurrent.TimeUnit

/**
 * Momento en que se responde el NMP-Q.
 *
 * @property id identificador que se guarda en la base de datos local (`initial` o `final`).
 * @since 0.10.0
 */
enum class QuestionnaireType(val id: String) {
    /** Al entrar por primera vez: datos generales + 20 ítems. */
    INITIAL("initial"),
    /** Desde el día 14 después del inicial: solo los 20 ítems. */
    FINAL("final")
}

/**
 * Datos generales que se piden solo en el cuestionario inicial.
 *
 * @property age edad en años, entre [MIN_AGE] y [MAX_AGE].
 * @property sex una de las opciones de [SEX_OPTIONS].
 * @property program programa académico, o `null` si no lo indicó.
 * @since 0.10.0
 */
data class Demographics(
    val age: Int,
    val sex: String,
    val program: String?
) {
    /** Constantes y funciones de apoyo de [Demographics]. */
    companion object {
        /** Opciones que se muestran para el sexo. */
        val SEX_OPTIONS = listOf("Masculino", "Femenino", "Otro", "Prefiero no decirlo")
        /** Edad mínima aceptada (18 años). Desde 0.12.0; antes era 12. */
        const val MIN_AGE = 18
        /** Edad máxima aceptada (26 años). Desde 0.12.0; antes era 99. */
        const val MAX_AGE = 26
    }
}

/**
 * Qué cuestionarios ha respondido el usuario y cuándo se habilita el final.
 *
 * @since 0.10.0
 */
data class QuestionnaireStatus(
    /** Fecha en que respondió el inicial, en milisegundos; `null` si no lo ha respondido. */
    val initialCompletedAt: Long? = null,
    /** Fecha en que respondió el final, en milisegundos; `null` si no lo ha respondido. */
    val finalCompletedAt: Long? = null,
    /** Datos generales del cuestionario inicial (para mostrarlos en Perfil). */
    val demographics: Demographics? = null
) {
    /** `true` si ya respondió el cuestionario inicial. */
    val initialCompleted: Boolean
        get() = initialCompletedAt != null

    /** `true` si ya respondió el cuestionario final. */
    val finalCompleted: Boolean
        get() = finalCompletedAt != null

    /** Desde cuándo se puede responder el final (null si falta el inicial). */
    val finalAvailableAt: Long?
        get() = initialCompletedAt?.plus(TimeUnit.DAYS.toMillis(FINAL_AFTER_DAYS))

    /**
     * Indica si el cuestionario final se puede responder ahora.
     *
     * Se habilita [FINAL_AFTER_DAYS] días después del inicial y solo una vez.
     *
     * @param nowMillis momento de referencia; por defecto, ahora.
     * @return `true` si ya pasaron los días y el final no se ha respondido.
     */
    fun isFinalAvailable(nowMillis: Long = System.currentTimeMillis()): Boolean {
        val availableAt = finalAvailableAt ?: return false
        return !finalCompleted && nowMillis >= availableAt
    }

    /** Constantes y funciones de apoyo de [QuestionnaireStatus]. */
    companion object {
        /** Días que deben pasar después del inicial para habilitar el final. */
        const val FINAL_AFTER_DAYS = 14L
    }
}

/**
 * Resultado de guardar un cuestionario.
 *
 * @since 0.10.0
 */
sealed class SubmitQuestionnaireResult {
    /** Se guardó correctamente. */
    data object Saved : SubmitQuestionnaireResult()
    /** Ya existía ese cuestionario; no se sobrescribe. */
    data object AlreadyDone : SubmitQuestionnaireResult()
    /**
     * Las respuestas o los datos generales no son válidos.
     *
     * @property reason mensaje para mostrar al usuario.
     */
    data class Invalid(val reason: String) : SubmitQuestionnaireResult()
    /** No se pudo guardar (por ejemplo, sin conexión). */
    data object Error : SubmitQuestionnaireResult()
}