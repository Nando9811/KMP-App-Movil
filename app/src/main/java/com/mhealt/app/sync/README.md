# sync — Paso de la analítica de uso a la base de datos local

Guarda en la base de datos local del celular, **dos veces al día (hacia las 12:05 y las 00:05)**, el resumen
de uso de los días terminados y la analítica diaria de uso. Es necesario
porque Android conserva los eventos de uso solo unos días.

Los puntos, tareas, insignias, retos y cuestionarios **no** esperan: se guardan
al momento porque la app los necesita para funcionar.

## Archivos

| Clase | Función |
|---|---|
| `StudySyncScheduler` | Programa la subida periódica de 12 horas que empieza en la próxima 00:05 o 12:05 (`mhealt_study_sync_twice_daily`). Cancela la sincronización anterior (`mhealt_daily_usage_sync`). |
| `StudySyncWorker` | Ejecuta `SyncDailyUsageUseCase` y sube `studyDaily/{fecha}`. |
| `QuestionnaireUploadWorker` / `QuestionnaireUploadScheduler` | Guarda en la base local el NMP-Q que quedó pendiente (ya no espera conexión) (`mhealt_nmpq_upload_<uid>`). |

## Cuándo se sube

| Momento | Desde dónde |
|---|---|
| Hacia las 00:05 y las 12:05 | Trabajo periódico `mhealt_study_sync_twice_daily` |
| Se programa al abrir la app y al iniciar sesión | `MainActivity` y `RootNavigation` → `StudySyncScheduler.schedule()` (si ya estaba programado, se conserva) |

Exige **conexión a internet**: si no hay, Android lo ejecuta en cuanto la haya.
Con el celular en reposo, Android puede retrasarlo. Si falla, se reintenta hasta 3 veces.

## Qué hace cada subida

1. Sin sesión iniciada, termina sin subir nada.
2. Guarda en `users/{uid}/dailyUsage/{yyyy-MM-dd}` los resúmenes de los últimos
   **5 días terminados** que falten (`data/device/DeviceDailyUsageSource`).
3. Revisa la configuración (`StudyLog.checkSettings`) y la guarda en el registro de hoy.
4. Calcula, para cada aviso con más de 15 minutos, los minutos de uso de otras
   apps en esos 15 minutos (`monitoring/service/StudyUsageService`).
5. Sube `users/{uid}/studyDaily/{yyyy-MM-dd}` de hoy (parcial), de ayer (cerrado,
   `final = true`) y de cualquier día anterior que quedara en el celular. Al subir
   un día cerrado se borra su registro local.

Unas 3 escrituras por usuario y subida (2 días de `studyDaily` y, a medianoche,
el `dailyUsage` de ayer).

## Qué se guarda

- `dailyUsage`: solo totales (minutos, encendidos, minutos por franja y uso de Equilibria).
- `studyDaily`: ver el modelo en `data/README.md`. Del uso de otras apps solo se
  guardan **minutos por tipo de app**; **nunca** sus nombres.

## Historial por versión

Qué se agregó o cambió en esta carpeta en cada versión (ver el historial
completo en el [README general](../../../../../../../../README.md#versiones)).

| Versión | Agregado | Modificado |
|---|---|---|
| `0.13.0` | `QuestionnaireUploadWorker` y `QuestionnaireUploadScheduler` (subida del NMP-Q guardado sin conexión); `StudySyncScheduler`, `StudySyncWorker` (subida al mediodía y a medianoche) | Se quitan `DailyUsageSyncScheduler` y `DailyUsageSyncWorker`: el uso diario se sube en la misma subida. |
| `0.8.0` | Carpeta creada: `DailyUsageSyncWorker`, `DailyUsageSyncScheduler` | — |
