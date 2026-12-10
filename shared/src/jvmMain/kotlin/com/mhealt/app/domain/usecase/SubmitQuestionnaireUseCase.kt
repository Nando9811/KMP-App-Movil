package com.mhealt.app.domain.usecase

import com.mhealt.app.domain.model.Badge
import com.mhealt.app.domain.model.nmpq.Demographics
import com.mhealt.app.domain.model.nmpq.NmpqCatalog
import com.mhealt.app.domain.model.nmpq.NmpqScore
import com.mhealt.app.domain.model.nmpq.QuestionnaireType
import com.mhealt.app.domain.model.nmpq.SubmitQuestionnaireResult
import com.mhealt.app.domain.repository.BadgeRepository
import com.mhealt.app.domain.repository.QuestionnaireRepository
import kotlin.coroutines.cancellation.CancellationException

/**
 * Valida, puntúa y guarda un cuestionario NMP-Q.
 * - Exige las 20 respuestas con valores de 1 a 7.
 * - El inicial exige además los datos generales (edad y sexo; programa opcional).
 * - Cada cuestionario se guarda una sola vez.
 * - Al guardar el final se gana la insignia "Mira cuánto avanzaste"
 *   (por responder, nunca por el puntaje).
 *
 * @since 0.10.0
 */
class SubmitQuestionnaireUseCase(
    private val questionnaireRepository: QuestionnaireRepository,
    private val badgeRepository: BadgeRepository
) {

    /**
     * Valida, puntúa y guarda un cuestionario NMP-Q.
     *
     * Al guardar el cuestionario final también desbloquea la insignia *Mira cuánto avanzaste*; si eso falla, el cuestionario igual queda guardado.
     *
     * @param uid ID del usuario en Firebase.
     * @param type cuestionario inicial o final.
     * @param answers 20 respuestas de 1 a 7, en orden.
     * @param demographics datos generales; obligatorios en el inicial y se ignoran en el final.
     * @return guardado, ya respondido, datos no válidos o error al guardar.
     */
    suspend operator fun invoke(
        uid: String,
        type: QuestionnaireType,
        answers: List<Int>,
        demographics: Demographics?
    ): SubmitQuestionnaireResult {
        if (answers.size != NmpqCatalog.totalQuestions) {
            return SubmitQuestionnaireResult.Invalid("Responde las ${NmpqCatalog.totalQuestions} afirmaciones.")
        }
        if (answers.any { it !in NmpqCatalog.MIN_VALUE..NmpqCatalog.MAX_VALUE }) {
            return SubmitQuestionnaireResult.Invalid("Hay respuestas sin marcar.")
        }

        val cleanDemographics = if (type == QuestionnaireType.INITIAL) {
            validDemographics(demographics)
                ?: return SubmitQuestionnaireResult.Invalid("Revisa tu edad y sexo.")
        } else {
            null
        }

        val score = NmpqScore.from(answers)

        return try {
            val saved = questionnaireRepository.save(uid, type, answers, score, cleanDemographics)
            if (!saved) return SubmitQuestionnaireResult.AlreadyDone

            if (type == QuestionnaireType.FINAL) unlockFinalBadge(uid)
            SubmitQuestionnaireResult.Saved
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            SubmitQuestionnaireResult.Error
        }
    }

    private fun validDemographics(demographics: Demographics?): Demographics? {
        val data = demographics ?: return null
        if (data.age !in Demographics.MIN_AGE..Demographics.MAX_AGE) return null
        if (data.sex !in Demographics.SEX_OPTIONS) return null

        val program = data.program?.trim()?.take(PROGRAM_MAX_LENGTH)?.takeIf { it.isNotEmpty() }
        return data.copy(program = program)
    }

    /**
     * Si la insignia falla, el cuestionario ya quedó guardado; CheckBadges no la
     * revisa, así que se intenta solo aquí.
     */
    private suspend fun unlockFinalBadge(uid: String) {
        try {
            badgeRepository.unlockBadges(uid, setOf(Badge.MIRA_CUANTO_AVANZASTE))
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            // El cuestionario es lo importante; la insignia no debe impedir guardarlo.
        }
    }

    private companion object {
        const val PROGRAM_MAX_LENGTH = 60
    }
}