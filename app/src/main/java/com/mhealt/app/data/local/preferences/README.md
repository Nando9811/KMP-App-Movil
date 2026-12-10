# data/local/preferences — Configuración guardada en el celular

Guarda las preferencias del usuario con `SharedPreferences`, es decir, **solo en
el celular**: no van a la base de datos local, se pierden al desinstalar la app y no se
comparten entre dispositivos.

## Archivos

| Clase | Archivo de preferencias | Qué guarda | Valor por defecto |
|---|---|---|---|
| `GoalPreference` | `mhealt_goal_preferences__<uid>` | Límite diario de uso, en minutos (1 a 1440), el cambio pendiente con el día en que empieza y el historial de límites (`limitFor`) | 240 min (4 h) |
| `ReminderPreference` | `mhealt_reminder_preferences__<uid>` | Recordatorio diario activo, hora y minuto | Desactivado, 8:00 |
| `InterventionPreference` | `mhealt_intervention_preferences__<uid>` | Pausas saludables activas y su duración (1, 3, 5 o 10 min), respiración guiada activa, descanso visual activo | Todo desactivado, 5 min |
| `VisualRestPreference` | `mhealt_visual_rest_preferences` | Seguimiento del descanso visual: uso acumulado al último descanso y al último aviso | Se reinicia cada día |
| `ConsentPreference` | `mhealt_consent_preferences` | Versión y fecha del consentimiento aceptado, y para qué cuenta ya se copió a la base de datos local | Sin aceptar |
| `SoundPreference` | `mhealt_sound_preferences__<uid>` | Sonido elegido para los avisos (clave de `NotificationSound`) | Erizo |
| `ProfileSetupPreference` | `mhealt_profile_setup` | Copia de los datos iniciales de cada cuenta (nombre, edad, programa), con claves por UID | Sin datos |
| `PetAnimationPreference` | `mhealt_pet_preferences__<uid>` | Si la mascota se muestra animada o quieta | Animada |
| `QuestionnaireLocalStore` | `mhealt_questionnaires` | NMP-Q respondidos sin internet (hasta que se suben) y cuándo se respondió cada uno, con claves por UID | Sin datos |
| `AccountPreferences` | `mhealt_account_preferences_meta` | Ayuda para guardar la configuración por cuenta (`<archivo>__<uid>`); recuerda qué cuenta heredó la configuración de antes | — |

`GoalPreference`, `ReminderPreference` e `InterventionPreference` son clases que
se crean con un `Context`. `VisualRestPreference` y `ConsentPreference` son `object` con funciones
que reciben el `Context`.

## Quién usa cada preferencia

- **`GoalPreference`** es la más importante, porque el límite diario se usa en
  casi toda la app: ánimo del erizo, aviso de límite, bono de +20 puntos, reto
  semanal, resumen de Progreso y Monitoreo. Se fija por primera vez en los
  datos iniciales (`setInitialDailyGoalMinutes`, rige hoy). Después se cambia en
  Objetivos → Límite diario, al aceptar el límite sugerido del NMP-Q y al
  aceptar la propuesta del reto semanal, siempre con
  `scheduleDailyGoalMinutes`: el cambio queda pendiente y rige desde mañana.
  `getDailyGoalMinutes` aplica el pendiente cuando llega su día.
- **`SoundPreference`**: la lee `NotificationHelper` para crear los canales;
  se cambia en los datos iniciales y desde Perfil.
- **`ProfileSetupPreference`**: `ProfileSetupGate`, el NMP-Q inicial (edad y
  programa), el saludo de Inicio y Perfil. Darse de baja la borra.
- **`ReminderPreference`**: pantalla de Recordatorios y `DailyReminderWorker`.
- **`InterventionPreference`**: pantalla de Intervenciones, Objetivos, Perfil y
  `VisualRestWorker`.
- **`VisualRestPreference`**: `VisualRestWorker` y el diálogo de descanso visual.
- **`ConsentPreference`**: `RootNavigation` (decide si mostrar el consentimiento),
  `ConsentSync` (sube la aceptación al iniciar sesión) y Perfil (fecha de
  aceptación y baja de la cuenta, que la borra).

## Otros datos locales

Fuera de esta carpeta también se guardan datos en el celular:

- `mhealt_goal_notification_preferences`: marcas de "aviso ya enviado hoy",
  dentro de `notifications/DailyGoalWorker`.
- `mhealt_task_notes`: notas de las tareas, en `data/local/TaskNoteStore`.

## Notas

- `GoalPreference` migra automáticamente el valor antiguo guardado en horas
  (`daily_goal_hours`) a minutos.
- Cerrar sesión no borra estas preferencias: si otra cuenta entra en el mismo
  celular, las conserva. Solo darse de baja borra `ConsentPreference`.
- La app tiene `android:allowBackup="false"`, así que estas preferencias no se
  restauran desde la copia de seguridad de Google al reinstalar.

## Historial por versión

Qué se agregó o cambió en esta carpeta en cada versión (ver el historial
completo en el [README general](../../../../../../../../../../README.md#versiones)).

| Versión | Agregado | Modificado |
|---|---|---|
| `0.14.0` | `RelaxSoundPreference` (sonido de relajación por actividad y su volumen) | — |
| `0.13.0` | `SoundPreference` (sonido de los avisos), `ProfileSetupPreference` (copia de los datos iniciales), `AccountPreferences` (configuración por cuenta), `PetAnimationPreference` (mascota animada o quieta), `QuestionnaireLocalStore` (NMP-Q sin conexión); `PetAppearanceStore` (copia local de la mascota y sus accesorios) | `GoalPreference`: los cambios de límite quedan pendientes y rigen desde el día siguiente (`scheduleDailyGoalMinutes`, `getPendingGoal`); el primer límite rige de inmediato (`setInitialDailyGoalMinutes`); se quitan `getDailyGoal()`, `saveDailyGoal()` y `saveDailyGoalMinutes()` `GoalPreference`: historial de límites (`limitFor`) para evaluar cada día con su límite. `GoalPreference`, `InterventionPreference`, `ReminderPreference` y `SoundPreference` se guardan por cuenta; la primera cuenta hereda la configuración anterior.; `ReminderPreference`: hasta 3 horas (`ReminderTime`, `reminder_times`); la hora antigua pasa a ser la primera |
| `0.12.0` | `ConsentPreference` (términos y privacidad) | La carpeta pasa de `preference/` a `data/local/preferences/` (paquete `com.mhealt.app.data.local.preferences`). |
| `0.4.0` | `ReminderPreference`, `InterventionPreference`, `VisualRestPreference` | — |
| `0.3.0` | Carpeta creada: `GoalPreference` (límite diario) | — |
