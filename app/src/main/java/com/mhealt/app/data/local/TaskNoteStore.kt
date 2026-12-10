package com.mhealt.app.data.local

import android.content.Context

/**
 * Guarda las notas de las tareas SOLO en el celular (nunca en Firestore).
 * Cada nota se separa por usuario, día y tarea, así cada cuenta ve solo las suyas.
 *
 * @since 0.10.0
 */
class TaskNoteStore(context: Context) {

    private val preferences = context.applicationContext.getSharedPreferences(
        PREFERENCES_NAME,
        Context.MODE_PRIVATE
    )

    /**
     * Nota guardada de una tarea.
     *
     * @param uid ID del usuario en Firebase.
     * @param date día en formato `yyyy-MM-dd`.
     * @param taskId ID de la tarea en el catálogo.
     * @return el texto de la nota, o vacío si no hay.
     */
    fun get(uid: String, date: String, taskId: Int): String =
        preferences.getString(key(uid, date, taskId), "").orEmpty()

    /**
     * Guarda la nota de una tarea.
     *
     * Quita los espacios de los extremos y corta el texto a [MAX_LENGTH] caracteres. Si la nota queda vacía, se borra.
     *
     * @param uid ID del usuario en Firebase.
     * @param date día en formato `yyyy-MM-dd`.
     * @param taskId ID de la tarea en el catálogo.
     * @param text texto escrito por el usuario.
     */
    fun save(uid: String, date: String, taskId: Int, text: String) {
        val clean = text.trim().take(MAX_LENGTH)
        preferences.edit().apply {
            if (clean.isEmpty()) remove(key(uid, date, taskId))
            else putString(key(uid, date, taskId), clean)
        }.apply()
    }

    private fun key(uid: String, date: String, taskId: Int) = "note_${uid}_${date}_$taskId"

    /** Constantes de [TaskNoteStore]. */
    companion object {
        private const val PREFERENCES_NAME = "mhealt_task_notes"
        /** Largo máximo de una nota, en caracteres. */
        const val MAX_LENGTH = 500
    }
}