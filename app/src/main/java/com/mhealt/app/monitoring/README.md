# monitoring — Lectura del uso del smartphone

Calcula cuánto y cómo se usa el celular a partir de las estadísticas de uso de
Android (`UsageStatsManager`). Todo se calcula en el teléfono: esta capa no
guarda nada por sí misma.

## Permiso necesario

Requiere el **acceso a datos de uso** (`PACKAGE_USAGE_STATS`). No es un permiso
que se acepte con un diálogo: el usuario lo activa en *Ajustes → Acceso a datos
de uso*. Sin él, todos los servicios devuelven `null`.

`usage/UsagePermissionManager` revisa si el permiso está activo y abre esa
pantalla de ajustes.

## Servicios (`service/`)

| Clase | Qué calcula | Lo usan |
|---|---|---|
| `UsageStatsService` | Tiempo total de pantalla de un día. | Inicio (ánimo del erizo), Monitoreo, workers de notificaciones |
| `ScreenFrequencyService` | Veces que se encendió la pantalla en un día (Android 9 o superior). | Monitoreo, resumen diario |
| `AppUsageService` | Tiempo por aplicación y por franja del día. | Monitoreo, resumen diario |
| `DayResultCache` | Guarda en memoria el resultado de cada día: los terminados no se vuelven a leer y el de hoy dura 30 s. Ahorra batería y tiempo. | Los tres servicios |

Todos reciben el día como una hora dentro de él (`dateMillis`) y trabajan de
00:00 a 24:00 en la zona horaria del celular. Si el día es hoy, cuentan hasta
el momento de la consulta.

## Cómo se mide el tiempo de uso

Android registra eventos cuando una app pasa al frente (`ACTIVITY_RESUMED`), sale
del frente (`ACTIVITY_PAUSED`) y cuando la pantalla se apaga
(`SCREEN_NON_INTERACTIVE`). A partir de ellos:

1. Una **sesión** empieza cuando alguna app pasa al frente y termina cuando ya
   no queda ninguna o cuando se apaga la pantalla.
2. Si hay apps superpuestas, el tiempo se cuenta una sola vez.
3. La consulta empieza 24 h antes para detectar apps que ya estaban abiertas a
   medianoche; solo se suma la parte que cae dentro del día.
4. `AppUsageService` reparte cada sesión hora por hora para asignarla a una
   franja: **madrugada** (0–6 h), **mañana** (6–12 h), **tarde** (12–18 h) y
   **noche** (18–24 h).

En Android 8 y 9 (API 26–28) se usan los eventos equivalentes
`MOVE_TO_FOREGROUND` y `MOVE_TO_BACKGROUND`. En Android 8 (API 26–27) además no
existe el evento de pantalla apagada ni el conteo de encendidos.

## Resumen diario (`data/device/DeviceDailyUsageSource`)

El resumen de un día ya terminado (`DailyUsageSummary`) lo arma
`DeviceDailyUsageSource`, que está en `data/device/` porque implementa el
contrato `domain/repository/DailyUsageSource`, pero usa estos servicios. Lo
usan la sincronización con la base de datos local, el bono de límite, las insignias, el
límite sugerido y el resumen de Progreso. El resumen trae:

- `totalMinutes`: uso total del día.
- `screenActivations`: veces que se encendió la pantalla.
- `minutesByPeriod`: minutos por franja (`madrugada`, `manana`, `tarde`, `noche`).
- `equilibriaMinutes` y `equilibriaOpens`: uso y aperturas de la propia app.
  Una apertura cuenta cuando la app pasa al frente viniendo de otra app o con
  la pantalla apagada; las ventanas del sistema (permisos, selector de Google)
  no cuentan como salir de la app.

**Privacidad:** el resumen guarda solo totales. Los nombres de otras
aplicaciones se muestran en la pantalla de Monitoreo, pero nunca se envían a
la base de datos local.

Un día **sin registros** devuelve `null` (no es lo mismo que 0 minutos) y no se
guarda.

## Limitaciones a tener en cuenta

- Android conserva los eventos detallados solo unos días (aprox. 7 a 10).
  Por eso la app guarda el resumen diario en la base de datos local (ver `sync/`).
- El tiempo incluye la pantalla de inicio del launcher, porque Android la
  registra como una app más.

## Historial por versión

Qué se agregó o cambió en esta carpeta en cada versión (ver el historial
completo en el [README general](../../../../../../../../README.md#versiones)).

| Versión | Agregado | Modificado |
|---|---|---|
| `0.13.0` | `service/DayResultCache` (resultados por día en memoria); `service/StudyUsageService` (minutos por tipo de app y uso de otras apps en los 15 minutos tras un aviso) | `UsageStatsService`, `ScreenFrequencyService`, `AppUsageService`: los días terminados se calculan una sola vez y hoy se reutiliza 30 s. `UsageStatsService.hasRecords` ya no cuenta los eventos del día anterior. |
| `0.12.0` | — | `DeviceDailyUsageSource` pasa a `data/device/`. |
| `0.8.0` | `DeviceDailyUsageSource`: resumen diario para la base de datos local, insignias y bono | — |
| `0.7.0` | — | `AppUsageService`: uso por franja del día y franja principal de cada app |
| `0.2.0` | Carpeta creada: `UsageStatsService`, `ScreenFrequencyService`, `AppUsageService`, `UsagePermissionManager` | — |
