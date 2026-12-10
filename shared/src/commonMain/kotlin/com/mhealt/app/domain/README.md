# domain — Reglas de negocio

Corazón de la app: modelos, contratos de repositorio y casos de uso. Aquí viven
las reglas de puntos, racha, insignias, reto semanal y NMP-Q.

Esta capa no conoce Firebase ni las pantallas: recibe datos a través de las
interfaces de `repository/` y la capa `data` (o `monitoring`) las implementa.
Por eso es la parte más fácil de probar con pruebas unitarias.

```
ui (ViewModels) ──llama──▶ domain/usecase ──usa──▶ domain/repository (interfaces)
                                                        ▲ implementan
                                        data/repository, monitoring/service
```

## Estructura

| Carpeta | Contenido |
|---|---|
| `model/` | Datos del dominio (`UserProfile`, `ProfileSetup`, `DailyProgress`, `Badge`, `PetMood`, `UserLevel`, `WeeklyChallenge`…) y resultados de operaciones (`TaskCompletionResult`, `GoogleAuthResult`…). |
| `model/catalog/` | Catálogo de actividades saludables por dificultad (`EasyActivities`, `MediumActivities`, `HardActivities`), reunido en `ActivityCatalog`. |
| `model/nmpq/` | Cuestionario de Nomofobia: ítems (`NmpqCatalog`), puntuación (`NmpqScore`), tipos y datos generales (`Questionnaire`) y límite sugerido (`LimitSuggestion`). |
| `model/consent/` | Texto de los términos y la privacidad (`ConsentDocument`): tarjetas del resumen, casillas, secciones del documento completo y versión vigente. |
| `repository/` | Interfaces que el dominio necesita. `DailyUsageSource` es la única que implementa `monitoring` (lee el uso del celular); las demás las implementa `data`. |
| `usecase/` | Un caso de uso por acción. Cada archivo indica la historia de usuario (HU/HE) o épica (E) que cubre. |

## Casos de uso por funcionalidad

| Funcionalidad | Casos de uso |
|---|---|
| Acceso y perfil | `AuthenticateWithGoogleUseCase`, `GetCurrentUserUseCase`, `SignOutUseCase`, `UpdatePetNameUseCase` |
| Uso diario y resumen | `SyncDailyUsageUseCase`, `GetUsageHistoryUseCase`, `SummarizePeriodUseCase` |
| Tareas y puntos | `GetDailyTasksUseCase`, `CompleteTaskUseCase`, `SwapDailyTaskUseCase`, `RegisterPauseUseCase`, `RegisterPersonalTaskUseCase`, `ClaimLimitBonusUseCase` |
| Insignias y racha | `CheckBadgesUseCase`, `GetStreakUseCase`, `StreakCalculator` |
| Reto semanal | `WeeklyChallengeUseCase` |
| NMP-Q | `SubmitQuestionnaireUseCase`, `SuggestDailyLimitUseCase` |
| Consentimiento | `WithdrawFromStudyUseCase` |

## Reglas principales

### Puntos — `DailyProgress`, `ActivityDifficulty`
| Actividad | Puntos |
|---|---|
| Tarea del catálogo | Fácil 5 · Media 10 · Difícil 20 |
| Pausa saludable | 5 (solo las 3 primeras del día) |
| Tarea personal | 5 (máximo 3 al día; la interfaz las registra como fáciles) |
| Bono por cumplir el límite | 20 (se da al día siguiente, revisando hasta 5 días atrás) |

- Tope de **100 puntos por día**. Los puntos nunca se restan.
- Cada día hay **5 tareas**: 2 fáciles, 2 medias y 1 difícil. Se eligen según
  el usuario y la fecha, así que no cambian durante el día. Cada una se puede
  cambiar **una vez** por otra de la misma dificultad.

### Nivel — `UserLevel`
8 niveles según los puntos acumulados, de *Principiante* (0) a *Maestro zen*
(1000). El nivel nunca baja.

### Ánimo de la mascota — `PetMood`
Según el uso de hoy frente al límite diario: **feliz** por debajo del 80 %,
**normal** hasta el 100 %, **triste** si lo supera.

### Racha — `StreakCalculator`
- Un día cuenta si tuvo al menos una actividad (tarea, pausa, tarea personal o
  bono de límite).
- Hoy no rompe la racha mientras el día no termine.
- **Protector:** se perdona 1 día fallado por semana (lunes a domingo); un
  segundo día fallado reinicia la racha.
- Se guarda también la mejor racha.

### Insignias — `Badge`, `CheckBadgesUseCase`
14 insignias que se ganan una sola vez y nunca se quitan: por actividades
(primer paso, respiración, pausas, mindfulness, tarea difícil), por cumplir el
límite, por racha (7 y 10 días), por uso en franjas (mañana y madrugada), por
superar el reto semanal y por responder el NMP-Q final. Desde 0.13.0, dos más
desbloquean mascotas: *Semana perfecta* (los 7 días de una semana del reto,
gato) y *Cuerpo y mente* (pausa y respiración guiada cada día de una semana de
lunes a domingo, perro).

### Puntos de pausas y respiración (0.13.0)
- Pausa: 1 pt (1 y 3 min), 3 pts (5 min) o 5 pts (10 min); solo las 3 primeras del día.
- Respiración guiada: 5 pts la primera del día; las demás se registran sin puntos.

### Tienda (0.13.0) — `model/pet/`, `ShopRepository`
- Accesorios (gorros, gafas, prendas y fondos) que se compran una vez con puntos y sirven para todas las mascotas.
- Puntos disponibles = `totalPoints` − `spentPoints`. Gastar no baja el nivel.

### Reto semanal — `WeeklyChallengeUseCase`
- Meta: cumplir el límite **5 de 7 días** (proporcional si la cuenta se creó a
  mitad de semana).
- La semana anterior se evalúa una sola vez. Si se superó, se gana la insignia
  *Reto superado* y se propone bajar el límite un **5 %**, redondeado a 15 min,
  sin bajar de 1 h ni del 70 % de la línea base. El usuario decide.

### NMP-Q — `NmpqScore`, `SuggestDailyLimitUseCase`
- La edad (**18 a 26 años**), el sexo (Masculino,
  Femenino, Otro o Prefiero no decirlo) y el programa se toman de los datos
  iniciales (`ProfileSetup`); solo si no están en el celular se piden en el
  inicial.
- 20 ítems con escala de 1 a 7, en 4 dimensiones: información, comodidad,
  comunicación y conectividad. Total de 20 a 140.
- Nivel orientativo (Yildirim y Correia, 2015): 20 ausencia · 21–59 leve ·
  60–99 moderada · 100 o más grave. El usuario no ve su nivel.
- El final se habilita **14 días** después del inicial. Se marca como cambio
  fiable una diferencia de 16 puntos o más (Jacobson y Truax, 1991).
- **Límite sugerido:** promedio de uso de los últimos 7 días, reducido 10 %
  (ausencia o leve), 15 % (moderada) o 20 % (grave), redondeado a 15 min y con
  un mínimo de 1 h.

### Datos iniciales — `ProfileSetup`
- Nombre de 2 a 30 letras, edad de 18 a 26 años y programa de 3 a 60
  caracteres (`ProfileSetup.validate`).
- El límite diario elegido ahí rige desde hoy. Cualquier cambio posterior
  rige desde el día siguiente (ver `GoalPreference`).

### Consentimiento — `ConsentDocument`, `WithdrawFromStudyUseCase`
- El consentimiento se acepta antes de iniciar sesión. Si cambia
  `ConsentDocument.VERSION`, se vuelve a pedir a todos.
- Darse de baja marca la baja en la base de datos local o, si el usuario lo
  pide, borra todos sus datos. En ambos casos se cierra la sesión.

## Convenciones

- Los casos de uso se llaman como funciones: `completeTaskUseCase(uid, date, task)`
  (usan `operator fun invoke`).
- Las fechas viajan como texto `yyyy-MM-dd` en la zona horaria del celular.
- Cuando un caso de uso atrapa errores, vuelve a lanzar `CancellationException`
  para no romper la cancelación de corrutinas.

## Historial por versión

Qué se agregó o cambió en esta carpeta en cada versión (ver el historial
completo en el [README general](../../../../../../../../README.md#versiones)).

| Versión | Agregado | Modificado |
|---|---|---|
| `0.13.0` | `model/ProfileSetup` (datos iniciales); `model/pet/` (`PetType`, `Cosmetic`, `CosmeticSlot`, `PetAppearance`, `ShopState`, `PurchaseResult`); `ShopRepository`; `RegisterBreathingUseCase` | `PetMood`, `UserProfile`, `UserProfileRepository`, `UpdatePetNameUseCase`: la documentación habla del erizo en lugar del gato; nombre por defecto *Púas*; `UserProfileRepository`: `getSetup`, `saveSetup`; `ConsentDocument`: versión 1.1 (nombre, edad y programa al configurar la cuenta) `PetMood.CONFUNDIDO` (sin datos de uso). `ClaimLimitBonusUseCase` y `WeeklyChallengeUseCase` usan el límite de cada día; el reto revisa el uso de los días sin bono. `RegisterPauseUseCase`/`ProgressRepository.completePause` reciben `pauseId`. `DayStats.limitMinutes`. `DailyUsageSource.getTotalMinutes`.; `Badge`: 14 insignias (nuevas *Semana perfecta* y *Cuerpo y mente*); `DailyProgress`: `pausePointsFor` (1, 3 o 5 pts según la duración) y `BREATHING_POINTS`; `ActivityRecord.TYPE_BREATHING`; `CheckBadgesUseCase`: *Cuerpo y mente* y respiraciones en *Respira hondo*; `WeeklyChallengeUseCase`: *Semana perfecta* con 7 de 7 días; `UserProfile`: `appearance` y `displayPetName`; la racha y el historial cuentan las respiraciones `ConsentDocument` 1.2: tiempo por tipo de app en lugar de las apps usadas, datos de los avisos, configuración y sus cambios, tareas canceladas, versiones y subida dos veces al día. `ProfileSetup`: campo `sex` (obligatorio al guardar); `Demographics.SEX_OPTIONS`: Masculino, Femenino, Otro, Prefiero no decirlo. `PetMood.PREOCUPADO` (faltan 30 minutos o menos; `TRISTE` desde que se llega al límite). `StreakInfo`: días cumplidos, perdonados y primer día, con `statusOf` y `StreakDayStatus` para el calendario; `StreakCalculator` guarda los días que cubrió el protector. |
| `0.12.0` | `model/consent/ConsentDocument`, `ConsentRepository`, `WithdrawFromStudyUseCase` (términos y privacidad) | `Demographics`: edad aceptada de 18 a 26 años (antes de 12 a 99) |
| `0.11.0` | `WeeklyChallenge`, `WeeklyChallengeRepository`, `WeeklyChallengeUseCase` (reto semanal) | `Badge`: insignia *Reto superado* disponible; `ClaimLimitBonusUseCase`: revisa 5 días atrás en lugar de 2 |
| `0.10.0` | `model/nmpq/` completo (`NmpqCatalog`, `NmpqScore`, `Questionnaire`, `LimitSuggestion`), `QuestionnaireRepository`, `LimitSuggestionRepository`, `SubmitQuestionnaireUseCase`, `SuggestDailyLimitUseCase` | `Badge`: insignia *Mira cuánto avanzaste* disponible; `ActivityTask`: detecta las tareas de escribir (para las notas) |
| `0.9.0` | `DayStats`, `GetUsageHistoryUseCase`, `SummarizePeriodUseCase` (Resumen de Progreso) | `DailyUsageRepository`: lectura del historial |
| `0.8.0` | Gamificación: `DailyProgress`, `ActivityRecord`, `Badge`, `UserLevel`, `PetMood`, `StreakInfo`, `LimitBonus` y resultados de operaciones; repositorios `ProgressRepository`, `BadgeRepository`, `DailyUsageRepository`, `DailyUsageSource`; casos de uso de tareas, pausas, tareas personales, bono, insignias, racha (`StreakCalculator`), nombre del gato y sincronización del uso | `UserProfile`, `UserProfileRepository`: nombre del gato |
| `0.6.0` | `AuthUser`, `GoogleAuthResult`, `UserProfile`, `AuthRepository`, `UserProfileRepository`, `AuthenticateWithGoogleUseCase`, `GetCurrentUserUseCase`, `SignOutUseCase` (inicio de sesión y perfil) | — |
| `0.5.0` | Carpeta creada: `ActivityDifficulty`, `ActivityTask` y catálogo de actividades (`model/catalog/`) | — |
