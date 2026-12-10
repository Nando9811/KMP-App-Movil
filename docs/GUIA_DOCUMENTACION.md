# Guía de documentación del código

Reglas para documentar Equilibria (proyecto MHealt) de forma uniforme, de modo que otro programador
entienda qué hace cada clase, función y propiedad sin tener que leer toda su
implementación.

La documentación tiene tres niveles:

| Nivel | Dónde | Responde a |
|---|---|---|
| README general | `README.md` | ¿Qué es la app, cómo se ejecuta y cómo está organizada? |
| README de carpeta | `app/src/main/java/com/mhealt/app/<capa>/README.md` | ¿Qué hace esta capa, cómo fluyen los datos y qué reglas aplica? |
| KDoc | Encima de cada declaración en los archivos `.kt` | ¿Qué hace esta clase o función, qué recibe, qué devuelve y qué efectos tiene? |

Esta guía trata sobre todo del tercer nivel, el **KDoc**.

---

## 1. Qué es KDoc

KDoc es el formato de documentación de Kotlin (el equivalente a Javadoc). Es un
comentario que empieza con `/**` y va **justo encima** de la declaración, sin
líneas ni otros comentarios en medio:

```kotlin
/**
 * Resumen en una línea.
 *
 * Explicación más larga, si hace falta.
 *
 * @param nombre descripción del parámetro.
 * @return descripción de lo que devuelve.
 */
fun ejemplo(nombre: String): Int
```

Android Studio lo muestra al pasar el cursor sobre la función (o con
`Ctrl + Q`), y Dokka lo convierte en un sitio web de documentación.

Un comentario normal (`//`) **no** es KDoc: no aparece al pasar el cursor ni en
la documentación generada. Úsalo solo dentro de las funciones para explicar el
*por qué* de una línea.

---

## 2. Qué se documenta

### Siempre
- **Clases, objetos, interfaces y enums** públicos o `internal`.
- **Funciones públicas o `internal`**, incluidas las de interfaces (`domain/repository`).
- **Propiedades públicas** cuyo significado no sea obvio por el nombre, sobre todo
  en `data class` del dominio y en los `UiState`.
- **Constantes con valores de negocio** (`MAX_DAILY_POINTS`, `RELIABLE_CHANGE`,
  `REST_INTERVAL_MILLIS`): qué representan y de dónde sale el valor.
- **Composables públicos**: qué muestran y qué eventos devuelven.

### Cuando aporta
- Funciones `private` con lógica no evidente (cálculos, algoritmos, casos borde).
  Para estas basta un comentario `//` breve si no hace falta más.

### Nunca
- Lo que ya dice el nombre:
  ```kotlin
  /** Obtiene el nombre. */          // ✗ no aporta nada
  fun getName(): String
  ```
- Código comentado (`// val x = ...`): se borra; queda en el historial de git.
- Historia de cambios ("antes hacía X, ahora Y"): eso va en el commit y en el
  README de la carpeta.

---

## 3. Qué debe decir un buen KDoc

1. **Resumen en una línea**, con verbo en presente y tercera persona:
   "Registra…", "Calcula…", "Devuelve…". No "Esta función registra…".
2. **Reglas de negocio** que aplica, con una explicación breve
   cuando no sea obvia por el código.
3. **Unidades y formatos**: minutos o milisegundos, `yyyy-MM-dd`, rangos (1 a 7).
4. **Efectos secundarios**: escribe en la base de datos local, programa un worker, guarda en
   preferencias, muestra una notificación.
5. **Casos borde**: qué pasa sin permiso, sin conexión, sin sesión o sin datos.
6. **Hilos**: si debe llamarse fuera del hilo principal (por ejemplo, porque
   consulta las estadísticas de uso de Android).

---

## 4. Etiquetas

| Etiqueta | Uso | Ejemplo |
|---|---|---|
| `@param` | Cada parámetro de una función o constructor | `@param date Día en formato yyyy-MM-dd.` |
| `@property` | Propiedades declaradas en el constructor de una clase | `@property points Puntos ganados ese día (0 a 100).` |
| `@return` | Lo que devuelve, si no es `Unit` | `@return Minutos de uso, o null si no hay permiso.` |
| `@throws` | Excepciones que la función deja salir | `@throws Exception si falla la transacción.` |
| `@see` | Otra clase o función relacionada | `@see StreakCalculator` |
| `@since` | Versión en que se agregó (ver sección 7) | `@since 0.8.0` |
| `[Nombre]` | Enlace a otra declaración dentro del texto | `Devuelve [TaskCompletionResult.AlreadyDone] si…` |

KDoc admite Markdown: listas con `-`, código con `` `comillas` `` y negrita con
`**texto**`. Deja una línea en blanco (` *`) antes de una lista para que se
muestre bien.

---

## 5. Plantillas por tipo de archivo

### Caso de uso (`domain/usecase`)

```kotlin
/**
 * Registra una tarea del catálogo como completada y suma sus puntos.
 *
 * Es idempotente: si la tarea ya se registró ese día, no se guarda de nuevo
 * ni suma puntos.
 *
 * @property progressRepository Dónde se guarda el progreso (la base de datos local).
 * @since 0.8.0
 */
class CompleteTaskUseCase(
    private val progressRepository: ProgressRepository
) {
    /**
     * @param uid ID del usuario.
     * @param date Día de la tarea, en formato `yyyy-MM-dd`.
     * @param task Tarea del catálogo que se completó.
     * @return [TaskCompletionResult.Completed] con los puntos otorgados (pueden
     *   ser 0 si ya se llegó al tope diario), o [TaskCompletionResult.AlreadyDone]
     *   si ya estaba registrada.
     * @throws Exception si no se puede guardar.
     */
    suspend operator fun invoke(uid: String, date: String, task: ActivityTask): TaskCompletionResult
}
```

### Interfaz de repositorio (`domain/repository`)

Documenta **el contrato**: qué garantiza cualquier implementación, no cómo lo hace
la base de datos local.

```kotlin
/**
 * Lectura y registro del progreso de gamificación de un usuario.
 *
 * @since 0.8.0
 */
interface ProgressRepository {

    /**
     * Devuelve el progreso de un día. Si no hay registros, devuelve un
     * [DailyProgress] vacío (nunca null).
     *
     * @param date Día en formato `yyyy-MM-dd`.
     */
    suspend fun getDailyProgress(uid: String, date: String): DailyProgress
}
```

### Modelo de datos (`domain/model`)

Usa `@property` para cada campo cuyo significado no sea obvio.

```kotlin
/**
 * Progreso del usuario en un día.
 *
 * Se guarda en `users/{uid}/dailyProgress/{yyyy-MM-dd}`. Los puntos del día
 * tienen un tope y nunca se restan.
 *
 * @property date Día en formato `yyyy-MM-dd`.
 * @property points Puntos ganados ese día, de 0 a [MAX_DAILY_POINTS].
 * @property pauses Pausas saludables completadas hoy, con o sin puntos.
 * @property taskIds Tareas del día guardadas tras un cambio; vacía si se usa
 *   la selección automática.
 * @property swappedSlots Posiciones (0 a 4) de las tareas ya cambiadas hoy.
 * @since 0.8.0
 */
data class DailyProgress(...)
```

### Fuente de datos (`data/remote`, `data/local`)

Indica **la ruta exacta** donde lee o escribe.

```kotlin
/**
 * Guarda la decisión del usuario sobre el límite sugerido.
 *
 * Escribe el campo `limitSuggestion` del documento `users/{uid}`
 * sin modificar el resto del perfil.
 */
suspend fun save(uid: String, suggestion: LimitSuggestion, chosenMinutes: Int, accepted: Boolean)
```

### Servicio de monitoreo (`monitoring`)

Indica unidades, el rango de tiempo consultado y qué pasa sin permiso.

```kotlin
/**
 * Calcula el tiempo total de pantalla de un día, sin duplicar el tiempo de
 * apps superpuestas.
 *
 * Debe llamarse fuera del hilo principal: consulta los eventos de uso de Android.
 *
 * @param dateMillis Cualquier instante dentro del día que se quiere consultar.
 * @return El uso del día en milisegundos, o `null` si no hay permiso de datos de uso.
 */
fun getDailyUsage(context: Context, dateMillis: Long = System.currentTimeMillis()): DailyUsageData?
```

### ViewModel (`ui/<sección>/…ViewModel.kt`)

Documenta la clase, cada función pública (eventos de la pantalla) y el `UiState`.

```kotlin
/**
 * Estado de la pantalla de Inicio.
 *
 * @property usageMinutes Minutos de uso de hoy.
 * @property mood Ánimo del erizo calculado con [PetMood.fromUsage].
 * @property isBusy true mientras se guarda una acción; la interfaz bloquea las demás.
 */
data class HomeUiState(...)

/**
 * Vuelve a consultar el uso de hoy y el progreso en la base de datos local.
 * Se llama cada vez que Inicio vuelve al frente.
 */
fun refresh()
```

### Composable (`ui/<sección>`, `ui/components`)

Qué muestra, de dónde saca los datos y qué eventos devuelve.

```kotlin
/**
 * Tarjeta con las 5 tareas del día.
 *
 * Cada tarea se puede completar o cambiar una vez por otra de la misma
 * dificultad. Las tareas de escribir permiten una nota que se guarda solo
 * en el celular.
 *
 * @param tasks Tareas del día, en orden.
 * @param completedTaskIds IDs de las tareas ya realizadas hoy.
 * @param savingTaskId ID de la tarea que se está guardando, o null si ninguna.
 * @param onComplete Se llama al pulsar *Realizar* en una tarea.
 * @param onSwap Se llama con la posición (0 a 4) de la tarea a cambiar.
 * @since 0.8.0
 */
@Composable
fun DailyTasksCard(...)
```

El KDoc va **encima** de `@Composable` (y de cualquier otra anotación).

### Worker y scheduler (`notifications`, `sync`)

Cuándo corre, con qué restricciones y qué hace si no puede trabajar.

```kotlin
/**
 * Guarda en la base de datos local los resúmenes diarios de uso que falten.
 *
 * Corre cada 12 horas y al abrir la app, solo con conexión a internet.
 * Si no hay sesión o no hay permiso de datos de uso, termina sin hacer nada.
 * Si falla, se reintenta hasta 3 veces.
 *
 * @since 0.8.0
 */
class DailyUsageSyncWorker(...)
```

### Constantes

```kotlin
/** Tope de puntos por día. Evita que se acumulen puntos sin límite. */
const val MAX_DAILY_POINTS = 100

/**
 * Diferencia mínima entre el NMP-Q inicial y el final para considerar un
 * cambio fiable (Jacobson y Truax, 1991). Puede ajustarse con datos
 * propios.
 */
const val RELIABLE_CHANGE = 16
```

---

## 6. Estilo

- **Idioma:** español, sin tecnicismos innecesarios. Los nombres en el código
  siguen en inglés.
- **Verbos:** presente, tercera persona ("Calcula", "Devuelve", "Guarda").
- **Longitud:** el resumen cabe en una línea; el detalle, en pocas líneas. Si
  necesitas más de 15 líneas, probablemente va en el README de la carpeta.
- **Ancho:** líneas de máximo 100 caracteres.
- **Sin repetir tipos:** el tipo ya está en la firma.
  `@param date Día en formato yyyy-MM-dd.` y no `@param date String con la fecha.`
- **`null`:** di siempre qué significa cuando una función devuelve `null`.

---

## 7. Versiones en la documentación

El proyecto usa versionado semántico `0.MENOR.PARCHE` (ver el
[README general](../README.md#versiones)).

| Cambio | Qué actualizar |
|---|---|
| Archivo nuevo | KDoc de la clase o función principal con `@since` de la **próxima** versión. |
| Función o propiedad pública nueva en un archivo existente | `@since` en esa función o propiedad. |
| Cambio de comportamiento | El KDoc afectado y la fila *Modificado* del README de la carpeta. |
| Cualquier cambio en una carpeta | La tabla **Historial por versión** del README de esa carpeta. |
| Nueva versión publicada | `versionName` y `versionCode` (sube en 1) en `app/build.gradle.kts`, la fila *Sin publicar* del historial general y de cada carpeta pasa a la versión nueva, y la *Versión actual* del README general. |

Mientras la versión no se publique, los cambios se anotan en una fila
*Sin publicar* al inicio de cada historial.

El `@since` nunca cambia: indica cuándo **apareció** el elemento, no cuándo se
modificó por última vez.

---

## 8. Lista de revisión para Pull Requests

Antes de pedir revisión, comprueba:

- [ ] Toda clase, función y propiedad pública nueva tiene KDoc.
- [ ] Los parámetros con unidades, formatos o rangos los indican.
- [ ] Se mencionan los efectos secundarios (la base de datos local, workers, preferencias).
- [ ] Los elementos nuevos tienen `@since` con la próxima versión.
- [ ] El README de la carpeta refleja el cambio (descripción y *Historial por versión*).
- [ ] No queda código comentado ni comentarios desactualizados.

---

## 9. Ver la documentación

- **En Android Studio:** pasa el cursor sobre cualquier clase o función, o
  presiona `Ctrl + Q` (`F1` en macOS).
- **Como sitio web, con Dokka:**

  ```bash
  sh ./gradlew :app:dokkaGenerate
  ```

  Abre `app/build/dokka/html/index.html` en el navegador. El sitio tiene un
  buscador, una página por paquete, clase y función, y un enlace *source* al
  archivo en GitHub (rama `develop`).

  La configuración está en `app/build.gradle.kts` (bloque `dokka { }`) y la
  descripción de cada paquete en `app/Module.md`. Si agregas un paquete nuevo,
  agrega también su sección `# Package ...` en ese archivo.

- **Qué falta documentar:** al generar el sitio, Dokka muestra un aviso
  `Undocumented:` por cada declaración pública sin KDoc. Sirve para encontrar
  lo pendiente:

  ```bash
  sh ./gradlew :app:dokkaGenerate 2>&1 | grep "Undocumented:"
  ```
