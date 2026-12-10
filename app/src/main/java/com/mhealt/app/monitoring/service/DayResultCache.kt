package com.mhealt.app.monitoring.service

/**
 * Memoria de resultados por día para no volver a leer las estadísticas de
 * Android cada vez.
 *
 * Leer los eventos de uso de un día recorre miles de registros; es lo que
 * más batería y tiempo gasta el monitoreo. Un día que ya terminó no cambia,
 * así que su resultado se guarda mientras la app siga abierta. El de hoy se
 * guarda solo [TODAY_TTL_MILLIS], para que Inicio, Monitoreo y los avisos
 * que se abren casi a la vez no repitan la misma consulta.
 *
 * Vive solo en memoria (se pierde al cerrar la app) y guarda como máximo
 * [MAX_DAYS] días.
 *
 * @param T tipo del resultado.
 * @since 0.13.0
 */
internal class DayResultCache<T : Any> {

    private class Entry<T>(val value: T, val savedAt: Long, val isFinished: Boolean)

    private val entries = object : LinkedHashMap<Long, Entry<T>>(MAX_DAYS, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Long, Entry<T>>?): Boolean =
            size > MAX_DAYS
    }

    /**
     * Devuelve el resultado guardado del día o lo calcula con [compute].
     *
     * Si [compute] devuelve `null` (por ejemplo, sin permiso) no se guarda nada.
     *
     * @param startOfDay inicio del día, en milisegundos.
     * @param endOfDay inicio del día siguiente, en milisegundos.
     */
    fun getOrCompute(startOfDay: Long, endOfDay: Long, compute: () -> T?): T? {
        val now = System.currentTimeMillis()
        synchronized(entries) {
            entries[startOfDay]?.let { entry ->
                if (entry.isFinished || now - entry.savedAt < TODAY_TTL_MILLIS) return entry.value
            }
        }

        val value = compute() ?: return null
        synchronized(entries) {
            entries[startOfDay] = Entry(value, now, isFinished = endOfDay <= now)
        }
        return value
    }

    /** Borra todo lo guardado (por ejemplo, al cambiar de cuenta o de permiso). */
    fun clear() {
        synchronized(entries) { entries.clear() }
    }

    private companion object {
        const val MAX_DAYS = 45
        const val TODAY_TTL_MILLIS = 30_000L
    }
}

/**
 * Inicio del día de [dateMillis] y del día siguiente, en milisegundos y en la
 * zona horaria del celular.
 */
internal fun dayBoundsOf(dateMillis: Long): Pair<Long, Long> {
    val calendar = java.util.Calendar.getInstance().apply {
        timeInMillis = dateMillis
        set(java.util.Calendar.HOUR_OF_DAY, 0)
        set(java.util.Calendar.MINUTE, 0)
        set(java.util.Calendar.SECOND, 0)
        set(java.util.Calendar.MILLISECOND, 0)
    }
    val start = calendar.timeInMillis
    calendar.add(java.util.Calendar.DAY_OF_YEAR, 1)
    return start to calendar.timeInMillis
}
