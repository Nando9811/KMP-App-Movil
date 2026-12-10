# data — Acceso y almacenamiento de datos

Capa que habla con Firebase (Authentication y Cloud Firestore), con Google
(Credential Manager) y con el almacenamiento local del celular. Implementa los
contratos definidos en `domain/repository`, así el dominio no depende de Firebase.

```
domain/repository (interfaces)
        ▲ implementa
data/repository  ──usa──▶  data/remote/firebase  ──▶  Firebase Auth / Firestore
                           data/remote/google    ──▶  Credential Manager (Google)
                           data/local            ──▶  SharedPreferences del celular

domain/repository/DailyUsageSource
        ▲ implementa
data/device/DeviceDailyUsageSource  ──usa──▶  monitoring/service  ──▶  estadísticas de Android
```

## Estructura

| Carpeta | Contenido |
|---|---|
| `repository/` | Implementaciones (`*RepositoryImpl`) de los contratos del dominio. Solo delegan en las fuentes de datos. |
| `remote/firebase/` | Una fuente de datos (`*DataSource`) por tema: autenticación, perfil, progreso, insignias, uso diario, NMP-Q, sugerencia de límite, reto semanal y consentimiento. |
| `remote/google/` | `GoogleSignInDataSource`: abre el selector de cuentas de Google y entrega el ID Token que necesita Firebase. |
| `local/` | `TaskNoteStore`: notas de las tareas, guardadas solo en el celular. |
| `local/preferences/` | Configuración del usuario guardada solo en el celular: límite diario, recordatorio, intervenciones, descanso visual y aceptación del consentimiento. Ver su [README](local/preferences/README.md). |
| `device/` | `DeviceDailyUsageSource`: arma el resumen de uso de un día con las estadísticas de Android. Implementa `domain/repository/DailyUsageSource`. |

## Repositorios

| Repositorio | Fuente de datos | Para qué |
|---|---|---|
| `AuthRepositoryImpl` | `FirebaseAuthDataSource` | Iniciar sesión con Google, usuario actual, cerrar sesión |
| `UserProfileRepositoryImpl` | `FirestoreUserDataSource` | Leer y crear el perfil, nombre de la mascota |
| `ProgressRepositoryImpl` | `FirestoreProgressDataSource` | Tareas, pausas, tareas personales, bono de límite y puntos |
| `BadgeRepositoryImpl` | `FirestoreBadgeDataSource` | Leer actividades e insignias, guardar insignias nuevas |
| `DailyUsageRepositoryImpl` | `FirestoreDailyUsageDataSource` | Resúmenes diarios de uso |
| `QuestionnaireRepositoryImpl` | `FirestoreQuestionnaireDataSource` | Estado y respuestas del NMP-Q |
| `LimitSuggestionRepositoryImpl` | `FirestoreLimitSuggestionDataSource` | Límite sugerido y decisión del usuario |
| `WeeklyChallengeRepositoryImpl` | `FirestoreWeeklyChallengeDataSource` | Resultado y propuesta del reto semanal |
| `ConsentRepositoryImpl` | `FirestoreConsentDataSource` | Aceptación del consentimiento, baja de la cuenta y borrado de todos los datos |

## Modelo de datos en Firestore

Todo cuelga del documento del usuario, identificado por su UID de Firebase.

```
users/{uid}
│   uid, name, email, photoUrl, createdAt, petName, totalPoints,
│   preferredName, age, sex, program, setupCompletedAt (datos iniciales)
│   limitSuggestion { baselineMinutes, baselineDays, reductionPercent,
│                     suggestedMinutes, chosenMinutes, accepted, decidedAt }
│   consent { version, acceptedAt, withdrawnAt }
│
├── dailyProgress/{yyyy-MM-dd}
│       date, points, completedTaskIds, pauses, taskIds, swappedSlots,
│       personalTaskTitles, limitMet, updatedAt
│
├── activities/{id}            id = {fecha}_task_{id} | {fecha}_pause_{n}
│       date, type, refId,          | {fecha}_personal_{n} | {fecha}_limit
│       title, difficulty, basePoints, pointsAwarded, completedAt, ...
│
├── badges/{BADGE_ID}          ej. PRIMER_PASO
│       number, title, unlockedAt
│
├── dailyUsage/{yyyy-MM-dd}
│       date, totalMinutes, screenActivations, minutesByPeriod,
│       equilibriaMinutes, equilibriaOpens, savedAt
│
├── questionnaires/{initial | final}
│       type, answers[20], scores, total, level, levelLabel, completedAt
│       solo inicial: age, sex, program
│       solo final:   initialTotal, changeFromInitial, reliableChange
│
├── weeklyChallenges/{yyyy-Www}
│       weekStart, daysMet, requiredDays, availableDays, passed, limitMinutes,
│       proposedLimitMinutes, accepted, chosenMinutes, evaluatedAt, decidedAt
│
├── purchases/{COSMETIC_ID}
│       title, slot, price, purchasedAt
│
└── studyDaily/{yyyy-MM-dd}    (0.13.0; se sube al mediodía y a medianoche)
        date, final, uploadedAt, appVersion, androidVersion, sdkInt, limitMinutes,
        settings { sound, soundVolume, vibrationPulses, vibrationStrength,
                   limitAlerts, limitAlertOneHour, limitAlertThirtyMinutes,
                   limitAlertReached,
                   callsOnlyDuringTasks, pinScreenDuringTasks, petAnimated,
                   healthyBreaks, breakDuration, guidedBreathing, visualRest,
                   reminders, reminderTimes, limitMinutes, pendingLimit },
        settingsChanges [ { at, setting, from, to } ],
        notifications { limite_1h | limite_30min | limite_alcanzado |
                        recordatorio | descanso_visual:
                        { sent, withSound, withVibration, silencedByPhone, opened } },
        reactions { <tipo>: { measured, otherAppsMinutes15, avgOtherAppsMinutes15 } },
        pendingReactions,
        tasks { started, withCallsOnly, withPinnedScreen,
                cancelled [ { taskId, durationMinutes, elapsedSeconds, at } ] },
        minutesByCategory { redes_sociales, mensajeria, video, musica_audio, juegos,
                            navegador, fotos, noticias, mapas, productividad,
                            equilibria, otras }
```

Los días sin abrir Equilibria se ven en `dailyUsage` con `equilibriaOpens = 0`.

## Reglas que se cumplen en esta capa

- **Sin duplicados:** el ID de cada documento se arma con datos fijos (fecha,
  tipo, referencia o semana). Registrar dos veces lo mismo no crea otro
  documento ni suma puntos.
- **Transacciones:** tareas, pausas, tareas personales, bono de límite y
  cuestionarios se guardan en una transacción de Firestore: o se guarda todo o
  no se guarda nada.
- **Tope diario de puntos:** la transacción lee los puntos del día y nunca
  pasa de 100 (`DailyProgress.MAX_DAILY_POINTS`).
- **Cuestionarios y retos se escriben una sola vez:** nunca se sobrescriben.
- **Privacidad del uso:** `dailyUsage` guarda solo totales y `studyDaily` solo
  minutos por tipo de app (`StudyUsageService.categoryOf`); nunca se suben
  nombres de aplicaciones.
- **Analítica de uso (0.13.0):** `local/study/StudyLog` los junta en el celular
  (por cuenta y por día) y `sync/StudySyncWorker` los sube dos veces al día.
- **Notas locales:** `TaskNoteStore` nunca envía las notas a Firestore.
- **Consentimiento:** `consent` se escribe con `merge`, sin tocar el resto del
  perfil. Al darse de baja se marca `withdrawnAt`, o, si el usuario
  lo pide, se borran el documento `users/{uid}` y todas sus subcolecciones. La
  cuenta de Firebase Authentication no se borra.

## Requisitos

- `app/google-services.json` del proyecto de Firebase (no está en el
  repositorio, cada integrante debe tenerlo).
- El ID de cliente web de Google está en `remote/google/GoogleSignInDataSource.kt`.
- Las reglas de seguridad de Firestore se configuran en la consola de Firebase;
  no están en este repositorio.

## Historial por versión

Qué se agregó o cambió en esta carpeta en cada versión (ver el historial
completo en el [README general](../../../../../../../../README.md#versiones)).

| Versión | Agregado | Modificado |
|---|---|---|
| `0.14.0` | `local/preferences/RelaxSoundPreference` (`RelaxSound`, `RelaxSoundSettings`: sonido de relajación de la respiración y del descanso visual, por cuenta) | `StudyLog` sube los ajustes de sonido de relajación con la configuración. |
| `0.13.0` | `local/preferences/SoundPreference`, `local/preferences/ProfileSetupPreference`, `local/preferences/AccountPreferences`, `local/preferences/PetAnimationPreference`, `local/preferences/QuestionnaireLocalStore`; `remote/firebase/FirestoreShopDataSource` (compras en `purchases/` y apariencia en el perfil); `repository/ShopRepositoryImpl`; `local/preferences/PetAppearanceStore`; `local/preferences/FeedbackPreference` (`FeedbackSettings`, `VibrationStrength`); `local/study/StudyLog` (`StudyNotificationType`; registro local de la analítica de uso); `remote/firebase/FirestoreStudyDataSource` (`studyDaily`) | `FirestoreUserDataSource`, `UserProfileRepositoryImpl`: datos iniciales (`getSetup`, `saveSetup`); `GoalPreference`: cambios de límite desde el día siguiente `QuestionnaireRepositoryImpl`: sin internet guarda el NMP-Q en el celular y lo sube después. `FirestoreQuestionnaireDataSource`: `answeredAt` y `savedOffline` para lo subido tarde. `FirestoreProgressDataSource.completePause`: cada pausa con su propio ID, se registra una sola vez. `DeviceDailyUsageSource.getTotalMinutes`.; `FirestoreProgressDataSource`: puntos de pausa según la duración y `completeBreathing` (campo `breathings`); `FirestoreUserDataSource`: lee `selectedPet` y `equipped`; `ReminderPreference`: hasta 3 horas `VisualRestPreference`: el seguimiento del descanso visual es por cuenta. `FirestoreConsentDataSource`: el borrado incluye `purchases` y `studyDaily`. Las preferencias de configuración registran cada cambio en `StudyLog`. `FirestoreUserDataSource`, `ProfileSetupPreference`: guardan el sexo de Mis datos (`users/{uid}.sex`). `FeedbackSettings`: avisos del límite (`limitAlerts`, `limitAlertOneHour`, `limitAlertThirtyMinutes`, `limitAlertReached`), incluidos en `studyDaily.settings`. |
| `0.12.0` | `local/preferences/` (antes `preference/`); `device/DeviceDailyUsageSource` (antes en `monitoring/service/`); `FirestoreConsentDataSource`, `ConsentRepositoryImpl`, `local/preferences/ConsentPreference` (términos y privacidad) | — |
| `0.11.0` | `FirestoreWeeklyChallengeDataSource`, `WeeklyChallengeRepositoryImpl` (reto semanal) | — |
| `0.10.0` | `FirestoreQuestionnaireDataSource`, `QuestionnaireRepositoryImpl`, `FirestoreLimitSuggestionDataSource`, `LimitSuggestionRepositoryImpl` (NMP-Q y límite sugerido); `local/TaskNoteStore` (notas de tareas) | — |
| `0.9.0` | — | `FirestoreDailyUsageDataSource`, `DailyUsageRepositoryImpl`: lectura del historial para el Resumen |
| `0.8.0` | `FirestoreProgressDataSource`, `ProgressRepositoryImpl` (puntos y actividades); `FirestoreBadgeDataSource`, `BadgeRepositoryImpl` (insignias); `FirestoreDailyUsageDataSource`, `DailyUsageRepositoryImpl` (resumen diario de uso) | `FirestoreUserDataSource`, `UserProfileRepositoryImpl`: nombre del gato |
| `0.6.0` | Carpeta creada: `FirebaseAuthDataSource`, `GoogleSignInDataSource`, `FirestoreUserDataSource`, `AuthRepositoryImpl`, `UserProfileRepositoryImpl` (inicio de sesión y perfil) | — |
