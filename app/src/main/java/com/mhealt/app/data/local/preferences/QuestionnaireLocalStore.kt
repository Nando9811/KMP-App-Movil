package com.mhealt.app.data.local.preferences

import android.content.Context
import androidx.core.content.edit
import com.mhealt.app.domain.model.nmpq.Demographics
import com.mhealt.app.domain.model.nmpq.QuestionnaireType
import org.json.JSONArray
import org.json.JSONObject

/**
 * Copia en el celular de los cuestionarios NMP-Q de cada cuenta.
 *
 * - **Pendientes**: respuestas que no se pudieron subir a la base de datos local (sin
 *   internet). Se guardan aquí hasta que `QuestionnaireUploadWorker` las sube.
 * - **Respondidos**: cuándo se respondió cada cuestionario, para que la app
 *   sepa sin conexión que ya no tiene que pedirlo.
 *
 * Las respuestas no salen del celular por ninguna otra vía y se borran en
 * cuanto llegan a la base de datos local.
 *
 * @since 0.13.0
 */
object QuestionnaireLocalStore {

    private const val PREFERENCES = "mhealt_questionnaires"

    /**
     * Cuestionario respondido que espera conexión para subirse.
     *
     * @property type inicial o final.
     * @property answers 20 respuestas de 1 a 7.
     * @property demographics datos generales (solo en el inicial).
     * @property answeredAt cuándo se respondió, en milisegundos.
     */
    data class Pending(
        val type: QuestionnaireType,
        val answers: List<Int>,
        val demographics: Demographics?,
        val answeredAt: Long
    )

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)

    private fun pendingKey(uid: String, type: QuestionnaireType) = "pending_${uid}_${type.id}"
    private fun doneKey(uid: String, type: QuestionnaireType) = "done_${uid}_${type.id}"

    /** Guarda un cuestionario pendiente de subir (reemplaza uno anterior del mismo tipo). */
    fun savePending(context: Context, uid: String, pending: Pending) {
        val json = JSONObject()
            .put("answers", JSONArray(pending.answers))
            .put("answeredAt", pending.answeredAt)
        pending.demographics?.let {
            json.put("age", it.age).put("sex", it.sex).put("program", it.program ?: JSONObject.NULL)
        }
        prefs(context).edit {
            putString(pendingKey(uid, pending.type), json.toString())
            putLong(doneKey(uid, pending.type), pending.answeredAt)
        }
    }

    /** Cuestionarios de la cuenta que aún no llegan a la base de datos local. */
    fun getPending(context: Context, uid: String): List<Pending> =
        QuestionnaireType.entries.mapNotNull { type ->
            val raw = prefs(context).getString(pendingKey(uid, type), null) ?: return@mapNotNull null
            runCatching {
                val json = JSONObject(raw)
                val array = json.getJSONArray("answers")
                Pending(
                    type = type,
                    answers = List(array.length()) { array.getInt(it) },
                    demographics = if (json.has("age")) {
                        Demographics(
                            age = json.getInt("age"),
                            sex = json.getString("sex"),
                            program = json.optString("program").takeIf { json.has("program") && !json.isNull("program") }
                        )
                    } else {
                        null
                    },
                    answeredAt = json.getLong("answeredAt")
                )
            }.getOrNull()
        }

    /** Borra un pendiente que ya se subió (o que ya existía en la base de datos local). */
    fun removePending(context: Context, uid: String, type: QuestionnaireType) {
        prefs(context).edit { remove(pendingKey(uid, type)) }
    }

    /** Anota cuándo se respondió un cuestionario, según la base de datos local. */
    fun markDone(context: Context, uid: String, type: QuestionnaireType, completedAt: Long) {
        prefs(context).edit { putLong(doneKey(uid, type), completedAt) }
    }

    /** Cuándo se respondió el cuestionario, o `null` si el celular no lo sabe. */
    fun doneAt(context: Context, uid: String, type: QuestionnaireType): Long? =
        prefs(context).getLong(doneKey(uid, type), -1L).takeIf { it >= 0L }

    /** Borra todo lo de la cuenta (al darse de baja). */
    fun clear(context: Context, uid: String) {
        prefs(context).edit {
            QuestionnaireType.entries.forEach {
                remove(pendingKey(uid, it))
                remove(doneKey(uid, it))
            }
        }
    }
}
