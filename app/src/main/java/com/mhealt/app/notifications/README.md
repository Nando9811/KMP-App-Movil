# notifications — Avisos y recordatorios

Envía las notificaciones de la app. Cada tipo de aviso tiene un **worker** de
WorkManager que hace la revisión en segundo plano y un **scheduler** que lo
programa o lo cancela. WorkManager conserva lo programado aunque se cierre la
app o se reinicie el celular.

## Tipos de aviso

| Aviso | Worker | Scheduler | Cuándo corre | Se activa en |
|---|---|---|---|---|
| Cercanía al límite diario | `DailyGoalWorker` | `DailyGoalWorkScheduler` | Cada 15 min, y de inmediato al abrir la app o fijar el primer límite | Siempre (desde `MainActivity`) |
| Recordatorio diario | `DailyReminderWorker` | `DailyReminderScheduler` | Una vez al día, a la hora elegida | Objetivos → Recordatorios |
| Descanso visual (regla 20-20-20) | `VisualRestWorker` | `VisualRestWorkScheduler` | Cada 15 min | Objetivos → Intervenciones |
| Sugerencia de mindfulness (0.16.0) | `MindfulnessWorker` | `MindfulnessWorkScheduler` | Revisa cada 15 min; avisa según la frecuencia elegida (30 min a 4 h), solo de 7:00 a 22:00 | Objetivos → Mindfulness en movimiento |

### Límite diario (`DailyGoalWorker`)
Compara el uso de hoy con el límite guardado en `GoalPreference` y avisa una
sola vez por día en cada umbral:

1. Falta **1 hora** para el límite.
2. Faltan **30 minutos**.
3. Se **alcanzó** el límite.

Si el límite es de 1 hora o menos, el aviso de "falta 1 hora" no aplica. Las
marcas de "ya enviado hoy" se guardan en las preferencias
`mhealt_goal_notification_preferences`. Un cambio de límite rige desde el
día siguiente, así que no hace falta borrarlas.

### Recordatorio diario (`DailyReminderWorker`)
No es un trabajo periódico: es un trabajo único con retraso hasta la hora
elegida. Al ejecutarse, muestra el aviso y programa el del día siguiente.

### Mindfulness (`MindfulnessWorker`, 0.16.0)

Si el recordatorio está activado y ya pasó la frecuencia elegida desde la última
sugerencia, elige al azar una tarea acorde al momento del día
(`SuggestMindfulnessTaskUseCase` de `shared`) y la muestra en el canal
*Mindfulness*. Al tocar el aviso, `MindfulnessLaunch` lleva el id de la tarea a
la navegación, que abre el módulo con el detalle de esa tarea.

### Descanso visual (`VisualRestWorker`)
Avisa cada **20 minutos de uso acumulado** desde el último descanso completado
(no 20 minutos seguidos). El seguimiento se guarda en `VisualRestPreference` y
se reinicia cada día. Como el worker corre cada 15 min, el aviso puede llegar
algunos minutos después de cumplirse los 20.

## `NotificationHelper`

Centraliza la creación de notificaciones:

- Crea 3 canales de importancia alta (los avisos aparecen flotando):
  límite diario (`equilibria_limite_<sonido>`), recordatorios
  (`equilibria_recordatorios_<sonido>`) y descanso visual
  (`equilibria_descanso_visual_<sonido>`). Android no deja cambiar el sonido
  de un canal ya creado, así que el ID lleva la clave del sonido: al elegir
  otro se borran los canales viejos (también los `mhealt_*` de versiones
  anteriores) y se crean nuevos.
- Cada aviso muestra al erizo como imagen grande según el mensaje: triste al
  llegar al límite, normal al acercarse, feliz en recordatorios y descanso
  visual. El ícono pequeño es la silueta del erizo (`ic_notification`).
- Al pulsar un aviso se abre la app (`MainActivity`).
- Revisa el permiso `POST_NOTIFICATIONS` (Android 13 o superior) y que las
  notificaciones estén activas antes de mostrar cualquier aviso.
- Cada tipo de aviso tiene un ID fijo (1001 a 1005), así un aviso nuevo
  reemplaza al anterior del mismo tipo en lugar de acumularse.

## Sonidos — `NotificationSound`

| Sonido | Archivo |
|---|---|
| Erizo (por defecto) | `res/raw/sonido_erizo.ogg` |
| Campanita | `res/raw/sonido_campanita.ogg` |
| Gotita | `res/raw/sonido_gotita.ogg` |
| Melodía | `res/raw/sonido_melodia.ogg` |
| Sonido del celular | El de notificación del sistema |
| Sin sonido | Solo vibra |

Los cuatro propios se generaron por síntesis para la app (no tienen derechos
de terceros). El elegido se guarda en `SoundPreference`.

## Permisos

- `POST_NOTIFICATIONS`: se pide al abrir la app (`MainActivity`).
- Acceso a datos de uso: lo necesitan los avisos de límite y de descanso
  visual para medir el uso (ver `monitoring/`).

## Historial por versión

Qué se agregó o cambió en esta carpeta en cada versión (ver el historial
completo en el [README general](../../../../../../../../README.md#versiones)).

| Versión | Agregado | Modificado |
|---|---|---|
| `0.13.0` | `NotificationSound` (sonidos de los avisos); `AppFeedback` (sonido con volumen y vibración con toques y fuerza); `FocusMode` y `FocusRestoreWorker` (solo llamadas durante una tarea); `FeedbackResult` | `NotificationHelper`: canales de importancia alta con el sonido elegido, erizo en cada aviso, abre la app al pulsar; `DailyGoalWorker`: corrige el texto del aviso de límite alcanzado y pasa el ánimo del erizo `NotificationHelper`: dibujo del erizo confundido. `DailyGoalWorker`, `DailyReminderWorker`, `VisualRestWorker`: sin sesión no avisan.; `DailyReminderScheduler`, `DailyReminderWorker`: un aviso por cada hora (hasta 3, `mhealt_daily_reminder_{n}`); `NotificationHelper`: la imagen del aviso es la mascota elegida con sus accesorios; la imagen del aviso es un retrato cuadrado (con fondo) de la mascota que el usuario tiene en ese momento `NotificationHelper`: canales silenciosos (`equilibria_v2_*`); el sonido y la vibración los pone `AppFeedback`. `NotificationSound`: opción `MASCOTA` (por defecto) con el sonido del erizo, el gato o el perro. `DailyGoalWorker`: el registro de avisos enviados es por cuenta. `NotificationHelper`: registra cada aviso (sonido, vibración, silenciado) y su apertura para la analítica de uso; `AppFeedback.alert` devuelve qué hizo. `DailyGoalWorker`: respeta los avisos del límite elegidos en Ajustes de la app. Los avisos de "te quedan 30 minutos" y de descanso visual muestran a la mascota preocupada. |
| `0.6.0` | — | `DailyGoalWorker`, `NotificationHelper`: textos de "límite diario" en lugar de "objetivo diario" |
| `0.4.0` | `DailyReminderWorker`, `DailyReminderScheduler` (recordatorio diario); `VisualRestWorker`, `VisualRestWorkScheduler` (descanso visual) | `NotificationHelper`: canales de recordatorios y descanso visual |
| `0.3.0` | Carpeta creada: `DailyGoalWorker`, `DailyGoalWorkScheduler`, `NotificationHelper` (avisos del límite diario) | — |
