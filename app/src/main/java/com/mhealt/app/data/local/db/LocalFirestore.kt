package com.mhealt.app.data.local.db

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Date
import java.util.concurrent.Executors

/*
 * Base de datos local de la versión de prueba.
 *
 * Reemplaza a Cloud Firestore: guarda documentos y colecciones con las mismas
 * rutas (`users/{uid}/dailyProgress/{fecha}`…) en un archivo JSON dentro del
 * celular (`files/equilibria-db.json`). Imita solo la parte de la API de
 * Firestore que usan las fuentes de datos de esta carpeta, para que su lógica
 * (puntos, insignias, retos…) no cambie. Nada sale del celular.
 */

/**
 * Base de datos local con una API parecida a la de Firestore.
 *
 * Los datos viven en memoria y se escriben en disco en segundo plano después
 * de cada cambio. Todas las operaciones están sincronizadas, así que una
 * transacción local nunca se mezcla con otra.
 *
 * @since 0.15.0
 */
class LocalFirestore private constructor(private val file: File?) {

    private val lock = Any()
    private val documents: MutableMap<String, MutableMap<String, Any?>> = load()
    private val writer = Executors.newSingleThreadExecutor()

    /** Colección de primer nivel, por ejemplo `users`. */
    fun collection(name: String) = CollectionReference(this, name)

    /** Lote de escrituras que se aplican juntas al llamar a [WriteBatch.commit]. */
    fun batch() = WriteBatch(this)

    /**
     * Ejecuta [block] de forma atómica: nadie más lee ni escribe mientras corre.
     *
     * @return el resultado de [block], listo para [LocalTask.await].
     */
    fun <T> runTransaction(block: (Transaction) -> T): LocalTask<T> = LocalTask.of {
        synchronized(lock) {
            val transaction = Transaction(this)
            val result = block(transaction)
            transaction.pending.forEach { it() }
            if (transaction.pending.isNotEmpty()) persist()
            result
        }
    }

    // --- Operaciones internas sobre documentos ---

    internal fun read(path: String): Map<String, Any?>? = synchronized(lock) {
        documents[path]?.let { deepCopy(it) }
    }

    internal fun write(path: String, data: Map<String, Any?>, merge: Boolean, save: Boolean = true) {
        synchronized(lock) {
            val current = documents[path]
            val base = if (merge && current != null) current else mutableMapOf()
            documents[path] = mergeInto(base, data)
            if (save) persist()
        }
    }

    internal fun update(path: String, data: Map<String, Any?>, save: Boolean = true) {
        synchronized(lock) {
            val current = documents[path] ?: mutableMapOf()
            documents[path] = mergeInto(current, data, deep = false)
            if (save) persist()
        }
    }

    internal fun delete(path: String, save: Boolean = true) {
        synchronized(lock) {
            documents.remove(path)
            if (save) persist()
        }
    }

    internal fun query(collectionPath: String): List<Pair<String, Map<String, Any?>>> =
        synchronized(lock) {
            val prefix = "$collectionPath/"
            documents.entries
                .filter { it.key.startsWith(prefix) && !it.key.substring(prefix.length).contains('/') }
                .map { it.key.substring(prefix.length) to deepCopy(it.value) }
                .sortedBy { it.first }
        }

    internal fun <T> locked(block: () -> T): T = synchronized(lock) { block() }

    internal fun persist() {
        val target = file ?: return
        val text = synchronized(lock) { toJson(documents).toString() }
        writer.execute {
            runCatching {
                val temp = File(target.parentFile, target.name + ".tmp")
                temp.writeText(text)
                temp.renameTo(target)
            }
        }
    }

    /** Borra todos los datos guardados (se usa en pruebas). */
    fun clearAll() {
        synchronized(lock) {
            documents.clear()
            persist()
        }
    }

    private fun load(): MutableMap<String, MutableMap<String, Any?>> {
        val result = mutableMapOf<String, MutableMap<String, Any?>>()
        val source = file
        if (source == null || !source.exists()) return result
        runCatching {
            val root = JSONObject(source.readText())
            root.keys().forEach { path ->
                @Suppress("UNCHECKED_CAST")
                result[path] = fromJson(root.getJSONObject(path)) as MutableMap<String, Any?>
            }
        }
        return result
    }

    // Aplica [data] sobre [base], resolviendo los valores especiales de [FieldValue].
    private fun mergeInto(
        base: MutableMap<String, Any?>,
        data: Map<String, Any?>,
        deep: Boolean = true
    ): MutableMap<String, Any?> {
        for ((key, value) in data) {
            val current = base[key]
            base[key] = when {
                value is FieldValue -> value.resolve(current)
                deep && value is Map<*, *> && current is MutableMap<*, *> -> {
                    @Suppress("UNCHECKED_CAST")
                    mergeInto(current as MutableMap<String, Any?>, value.stringKeys())
                }
                else -> normalize(value, current)
            }
        }
        return base
    }

    // Convierte a los tipos que guardaría Firestore (Int -> Long, Float -> Double…).
    private fun normalize(value: Any?, current: Any? = null): Any? = when (value) {
        null -> null
        is FieldValue -> value.resolve(current)
        is Int -> value.toLong()
        is Short -> value.toLong()
        is Byte -> value.toLong()
        is Float -> value.toDouble()
        is Date -> Timestamp(value)
        is Map<*, *> -> value.stringKeys().mapValuesTo(mutableMapOf()) { normalize(it.value) }
        is Iterable<*> -> value.map { normalize(it) }
        is Array<*> -> value.map { normalize(it) }
        is Enum<*> -> value.name
        else -> value
    }

    private fun Map<*, *>.stringKeys(): Map<String, Any?> =
        entries.associate { it.key.toString() to it.value }

    /** Punto de acceso a la base de datos local. */
    companion object {
        private const val FILE_NAME = "equilibria-db.json"

        @Volatile
        private var instance: LocalFirestore? = null

        /**
         * Prepara la base de datos con el contexto de la app. Se llama una vez
         * desde [com.mhealt.app.EquilibriaApp].
         */
        fun init(context: Context) {
            if (instance != null) return
            synchronized(this) {
                if (instance == null) {
                    instance = LocalFirestore(File(context.filesDir, FILE_NAME))
                }
            }
        }

        /**
         * Devuelve la base de datos. Si no se llamó a [init], usa una solo en
         * memoria (por ejemplo, en vistas previas de Compose).
         */
        fun getInstance(): LocalFirestore =
            instance ?: synchronized(this) {
                instance ?: LocalFirestore(null).also { instance = it }
            }

        internal fun deepCopy(map: Map<String, Any?>): MutableMap<String, Any?> =
            map.mapValuesTo(mutableMapOf()) { copyValue(it.value) }

        private fun copyValue(value: Any?): Any? = when (value) {
            is Map<*, *> -> value.entries.associateTo(mutableMapOf()) { it.key.toString() to copyValue(it.value) }
            is List<*> -> value.map { copyValue(it) }
            else -> value
        }

        private fun toJson(value: Any?): Any = when (value) {
            null -> JSONObject.NULL
            is Timestamp -> JSONObject().put(TIMESTAMP_KEY, value.millis)
            is Map<*, *> -> JSONObject().apply { value.forEach { (k, v) -> put(k.toString(), toJson(v)) } }
            is List<*> -> JSONArray().apply { value.forEach { put(toJson(it)) } }
            else -> value
        }

        private fun fromJson(value: Any?): Any? = when (value) {
            null, JSONObject.NULL -> null
            is JSONObject ->
                if (value.length() == 1 && value.has(TIMESTAMP_KEY)) Timestamp(value.getLong(TIMESTAMP_KEY))
                else mutableMapOf<String, Any?>().apply {
                    value.keys().forEach { put(it, fromJson(value.get(it))) }
                }
            is JSONArray -> (0 until value.length()).map { fromJson(value.get(it)) }
            is Int -> value.toLong()
            is Long -> value
            is Number -> value.toDouble()
            else -> value
        }

        private const val TIMESTAMP_KEY = "__timestamp"
    }
}

/**
 * Resultado de una operación local. Ya está calculado; [await] lo devuelve o
 * lanza el error que hubo, igual que `Task.await()` de Firebase.
 *
 * @since 0.15.0
 */
class LocalTask<T> private constructor(private val result: Result<T>) {

    /** Devuelve el resultado o lanza el error de la operación. */
    fun await(): T = result.getOrThrow()

    /** Crea tareas a partir de un bloque que se ejecuta de inmediato. */
    companion object {
        /** Ejecuta [block] y guarda su resultado o su error. */
        fun <T> of(block: () -> T): LocalTask<T> = LocalTask(runCatching(block))
    }
}

/**
 * Colección de documentos, por ejemplo `users/{uid}/activities`.
 *
 * @since 0.15.0
 */
open class Query internal constructor(
    internal val db: LocalFirestore,
    internal val path: String,
    private val idFilter: Set<String>? = null,
    private val startId: String? = null,
    private val endId: String? = null
) {
    /** Filtra por ID de documento (solo se admite [FieldPath.documentId]). */
    fun whereIn(field: FieldPath, values: List<Any>): Query =
        Query(db, path, values.map { it.toString() }.toSet(), startId, endId)

    /** Ordena por ID de documento; los resultados ya salen en ese orden. */
    @Suppress("UNUSED_PARAMETER")
    fun orderBy(field: FieldPath): Query = this

    /** Primer ID incluido (orden alfabético). */
    fun startAt(value: Any): Query = Query(db, path, idFilter, value.toString(), endId)

    /** Último ID incluido (orden alfabético). */
    fun endAt(value: Any): Query = Query(db, path, idFilter, startId, value.toString())

    /** Lee los documentos de la colección que cumplen los filtros. */
    fun get(): LocalTask<QuerySnapshot> = LocalTask.of {
        val docs = db.query(path)
            .filter { (id, _) -> idFilter == null || id in idFilter }
            .filter { (id, _) -> startId == null || id >= startId }
            .filter { (id, _) -> endId == null || id <= endId }
            .map { (id, data) -> DocumentSnapshot(DocumentReference(db, "$path/$id"), data) }
        QuerySnapshot(docs)
    }
}

/**
 * Referencia a una colección.
 *
 * @since 0.15.0
 */
class CollectionReference internal constructor(db: LocalFirestore, path: String) : Query(db, path) {
    /** Documento [id] dentro de la colección. */
    fun document(id: String) = DocumentReference(db, "$path/$id")
}

/**
 * Referencia a un documento, por ejemplo `users/{uid}`.
 *
 * @property path ruta completa del documento.
 * @since 0.15.0
 */
class DocumentReference internal constructor(
    internal val db: LocalFirestore,
    val path: String
) {
    /** ID del documento (último tramo de la ruta). */
    val id: String get() = path.substringAfterLast('/')

    /** Subcolección [name] dentro del documento. */
    fun collection(name: String) = CollectionReference(db, "$path/$name")

    /** Lee el documento. */
    fun get(): LocalTask<DocumentSnapshot> = LocalTask.of { DocumentSnapshot(this, db.read(path)) }

    /** Reemplaza el documento, o lo combina con lo que había si se pasa [SetOptions.merge]. */
    fun set(data: Map<String, Any?>, options: SetOptions? = null): LocalTask<Unit> =
        LocalTask.of { db.write(path, data, merge = options?.merge == true) }

    /** Cambia solo los campos indicados. */
    fun update(data: Map<String, Any?>): LocalTask<Unit> = LocalTask.of { db.update(path, data) }

    /** Cambia uno o varios campos: `update("a", 1, "b", 2)`. */
    fun update(field: String, value: Any?, vararg more: Any?): LocalTask<Unit> =
        LocalTask.of { db.update(path, pairs(field, value, more)) }

    /** Borra el documento (no sus subcolecciones, igual que Firestore). */
    fun delete(): LocalTask<Unit> = LocalTask.of { db.delete(path) }
}

internal fun pairs(field: String, value: Any?, more: Array<out Any?>): Map<String, Any?> {
    val result = linkedMapOf(field to value)
    more.toList().chunked(2).forEach { if (it.size == 2) result[it[0].toString()] = it[1] }
    return result
}

/**
 * Lectura de un documento.
 *
 * @property reference documento leído.
 * @since 0.15.0
 */
class DocumentSnapshot internal constructor(
    val reference: DocumentReference,
    private val fields: Map<String, Any?>?
) {
    /** ID del documento. */
    val id: String get() = reference.id

    /** Todos los campos, o `null` si el documento no existe. */
    val data: Map<String, Any?>? get() = fields

    /** `true` si el documento existe. */
    fun exists(): Boolean = fields != null

    /** Valor del campo, o `null`. */
    fun get(field: String): Any? = fields?.get(field)

    /** Campo numérico como Long, o `null`. */
    fun getLong(field: String): Long? = (get(field) as? Number)?.toLong()

    /** Campo numérico como Double, o `null`. */
    fun getDouble(field: String): Double? = (get(field) as? Number)?.toDouble()

    /** Campo de texto, o `null`. */
    fun getString(field: String): String? = get(field) as? String

    /** Campo booleano, o `null`. */
    fun getBoolean(field: String): Boolean? = get(field) as? Boolean

    /** Campo de fecha y hora, o `null`. */
    fun getTimestamp(field: String): Timestamp? = get(field) as? Timestamp

    /** `true` si el campo existe. */
    fun contains(field: String): Boolean = fields?.containsKey(field) == true
}

/**
 * Resultado de leer una colección.
 *
 * @property documents documentos encontrados, ordenados por ID.
 * @since 0.15.0
 */
class QuerySnapshot internal constructor(val documents: List<DocumentSnapshot>) {
    /** `true` si no hay documentos. */
    val isEmpty: Boolean get() = documents.isEmpty()
}

/**
 * Transacción: las lecturas ven el estado actual y las escrituras se aplican
 * todas juntas al terminar el bloque.
 *
 * @since 0.15.0
 */
class Transaction internal constructor(private val db: LocalFirestore) {
    internal val pending = mutableListOf<() -> Unit>()

    /** Lee un documento. */
    fun get(reference: DocumentReference): DocumentSnapshot =
        DocumentSnapshot(reference, db.read(reference.path))

    /** Escribe un documento al terminar la transacción. */
    fun set(reference: DocumentReference, data: Map<String, Any?>, options: SetOptions? = null): Transaction {
        pending += { db.write(reference.path, data, merge = options?.merge == true, save = false) }
        return this
    }

    /** Cambia campos de un documento al terminar la transacción. */
    fun update(reference: DocumentReference, data: Map<String, Any?>): Transaction {
        pending += { db.update(reference.path, data, save = false) }
        return this
    }

    /** Cambia uno o varios campos: `update(ref, "a", 1, "b", 2)`. */
    fun update(reference: DocumentReference, field: String, value: Any?, vararg more: Any?): Transaction =
        update(reference, pairs(field, value, more))

    /** Borra un documento al terminar la transacción. */
    fun delete(reference: DocumentReference): Transaction {
        pending += { db.delete(reference.path, save = false) }
        return this
    }
}

/**
 * Lote de escrituras que se aplican juntas.
 *
 * @since 0.15.0
 */
class WriteBatch internal constructor(private val db: LocalFirestore) {
    private val pending = mutableListOf<() -> Unit>()

    /** Agrega la escritura de un documento. */
    fun set(reference: DocumentReference, data: Map<String, Any?>, options: SetOptions? = null): WriteBatch {
        pending += { db.write(reference.path, data, merge = options?.merge == true, save = false) }
        return this
    }

    /** Agrega el cambio de campos de un documento. */
    fun update(reference: DocumentReference, data: Map<String, Any?>): WriteBatch {
        pending += { db.update(reference.path, data, save = false) }
        return this
    }

    /** Agrega el borrado de un documento. */
    fun delete(reference: DocumentReference): WriteBatch {
        pending += { db.delete(reference.path, save = false) }
        return this
    }

    /** Aplica todas las escrituras y las guarda en disco. */
    fun commit(): LocalTask<Unit> = LocalTask.of {
        db.locked { pending.forEach { it() } }
        db.persist()
    }
}

/**
 * Opciones de escritura.
 *
 * @property merge `true` para combinar con el documento existente en lugar de reemplazarlo.
 * @since 0.15.0
 */
class SetOptions private constructor(val merge: Boolean) {
    /** Opciones disponibles. */
    companion object {
        /** Combina los campos con los que ya tenía el documento. */
        fun merge() = SetOptions(true)
    }
}

/**
 * Ruta de campo especial. Solo se usa [documentId].
 *
 * @since 0.15.0
 */
class FieldPath private constructor() {
    /** Rutas disponibles. */
    companion object {
        private val DOCUMENT_ID = FieldPath()

        /** El ID del documento. */
        fun documentId(): FieldPath = DOCUMENT_ID
    }
}

/**
 * Fecha y hora guardada en la base de datos.
 *
 * @property millis milisegundos desde 1970.
 * @since 0.15.0
 */
class Timestamp(val millis: Long) {
    /** Crea la marca a partir de una fecha. */
    constructor(date: Date) : this(date.time)

    /** La marca como [Date]. */
    fun toDate(): Date = Date(millis)

    /** Marcas de tiempo frecuentes. */
    companion object {
        /** La hora actual. */
        fun now() = Timestamp(System.currentTimeMillis())
    }
}

/**
 * Valores especiales que se calculan al escribir, como en Firestore.
 *
 * @since 0.15.0
 */
abstract class FieldValue internal constructor() {

    internal abstract fun resolve(current: Any?): Any?

    /** Valores disponibles. */
    companion object {
        /** Hora del momento de la escritura (en el celular). */
        fun serverTimestamp(): FieldValue = object : FieldValue() {
            override fun resolve(current: Any?) = Timestamp.now()
        }

        /** Suma [delta] al número que había (o a 0). */
        fun increment(delta: Long): FieldValue = object : FieldValue() {
            override fun resolve(current: Any?) = ((current as? Number)?.toLong() ?: 0L) + delta
        }

        /** Suma [delta] al número que había (o a 0). */
        fun increment(delta: Double): FieldValue = object : FieldValue() {
            override fun resolve(current: Any?) = ((current as? Number)?.toDouble() ?: 0.0) + delta
        }

        /** Agrega a la lista los elementos que no estaban. */
        fun arrayUnion(vararg elements: Any?): FieldValue = object : FieldValue() {
            override fun resolve(current: Any?): Any {
                val list = (current as? List<*>)?.toMutableList() ?: mutableListOf()
                elements.map { if (it is Int) it.toLong() else it }
                    .forEach { if (it !in list) list += it }
                return list
            }
        }

        /** Quita de la lista los elementos indicados. */
        fun arrayRemove(vararg elements: Any?): FieldValue = object : FieldValue() {
            override fun resolve(current: Any?): Any {
                val remove = elements.map { if (it is Int) it.toLong() else it }
                return (current as? List<*>)?.filterNot { it in remove } ?: emptyList<Any?>()
            }
        }
    }
}
