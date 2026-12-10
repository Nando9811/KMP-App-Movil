# Arquitectura de Equilibria

El código del proyecto se llama MHealt (paquete `com.mhealt.app`); el nombre
visible de la app es Equilibria.

Este documento explica cómo está organizado el código y cómo se comunican sus
partes. El detalle de cada carpeta está en su propio README, y la descripción
de cada clase y función está en el KDoc (ver
[Documentación del código](../../README.md#documentación-del-código)).

## Capas

La app sigue **MVVM** con tres capas principales y tres de apoyo:

```
              ┌───────────────────────────── ui ─────────────────────────────┐
              │  Pantallas (Compose)  ──eventos──▶  ViewModel                 │
              │        ▲                               │                      │
              │        └──── uiState (StateFlow) ◀─────┘                      │
              └────────────────────────────────┬─────────────────────────────┘
                                               │ llama
              ┌──────────────────────────── domain ──────────────────────────┐
              │  usecase (reglas)  ──usa──▶  repository (interfaces)  model   │
              └────────────────────────────────▲─────────────────────────────┘
                                               │ implementa
              ┌───────────────────────────── data ───────────────────────────┐
              │  repository (*Impl)  ──▶  local/db (LocalFirestore, JSON)    │
              │  local (notas, preferences)    device (resumen diario)        │
              └──────────────────────────────────────────────────────────────┘

   Apoyo:  monitoring (estadísticas de Android)
           notifications (avisos y trabajos en segundo plano)
           sync (paso del uso a la base de datos local)
```

| Capa | Qué hace | Depende de |
|---|---|---|
| [`ui`](../../app/src/main/java/com/mhealt/app/ui/README.md) | Dibuja las pantallas y guarda su estado. Una carpeta por sección, con sus pantallas y su ViewModel. | `domain`, `data`, `monitoring` |
| [`domain`](../../app/src/main/java/com/mhealt/app/domain/README.md) | Reglas de negocio: puntos, racha, insignias, reto semanal, NMP-Q y consentimiento. Kotlin puro, sin Android ni base de datos. | Nada |
| [`data`](../../app/src/main/java/com/mhealt/app/data/README.md) | Lee y guarda datos: la base de datos local (`LocalFirestore`), la cuenta de prueba, configuración en el celular y resumen diario de uso. | `domain`, `monitoring` |
| [`monitoring`](../../app/src/main/java/com/mhealt/app/monitoring/README.md) | Calcula el uso del celular con `UsageStatsManager`. | Android |
| [`notifications`](../../app/src/main/java/com/mhealt/app/notifications/README.md) | Avisos del límite, recordatorio diario y descanso visual con WorkManager. | `monitoring`, `data` |
| [`sync`](../../app/src/main/java/com/mhealt/app/sync/README.md) | Guarda en la base de datos local el resumen de uso de cada día terminado. | `domain`, `data` |

**Regla principal:** `domain` no conoce a nadie. Así las reglas de negocio se
pueden leer y probar sin base de datos ni Android. Si un caso de uso necesita datos,
pide una interfaz en `domain/repository` y `data` la implementa.

## Ejemplo: completar una tarea del día

```
HomeScreen ── toca "Hecho" ──▶ HomeViewModel.completeTask(task)
  HomeViewModel ──▶ CompleteTaskUseCase ──▶ ProgressRepository (interfaz)
    ProgressRepositoryImpl ──▶ LocalProgressDataSource.completeTask()
      Transacción en la base de datos local: crea la actividad, suma los puntos del día
      (tope de 100) y el total del perfil, o no guarda nada.
  HomeViewModel actualiza uiState ──▶ HomeScreen muestra los puntos
  HomeViewModel ──▶ CheckBadgesUseCase ──▶ insignias nuevas, si las hay
```

Casi todas las acciones siguen el mismo camino: pantalla → ViewModel → caso de
uso → repositorio → fuente de datos.

## Al abrir la app

1. `MainActivity` muestra la pantalla de inicio con el erizo, crea los canales
   de notificación, programa la comprobación del límite diario cada 15 minutos y
   la sincronización del uso cada 12 horas. Encima de la navegación pone la intro
   animada (`SplashIntro`, 2,4 s), y al terminar pide el permiso de notificaciones.
2. `RootNavigation` muestra los términos y la privacidad si no se ha aceptado la
   versión vigente (`ConsentDocument.VERSION`). Si el usuario no acepta, la app
   se cierra. La aceptación se guarda en el celular y se copia a la base de datos local
   (`users/{uid}.consent`) al entrar con sesión.
3. Después muestra la bienvenida si no hay sesión, o la app si la hay.
   Al iniciar sesión pide una sincronización inmediata.
4. `ProfileSetupGate` pide una sola vez los datos iniciales (nombre, edad, qué
   estudia, límite diario y sonido de los avisos). Primero mira la copia del
   celular (`ProfileSetupPreference`) y, si no está, `users/{uid}` en la base de datos local.
5. `QuestionnaireGate` exige el NMP-Q inicial antes de entrar y avisa del final
   cuando ya está disponible (día 14). Toma la edad y el programa de los datos
   iniciales.
6. `AppNavigation` muestra la barra inferior: Inicio, Monitoreo, Objetivos,
   Progreso y Perfil.

## Trabajos en segundo plano

| Trabajo | Cada cuánto | Lo programa |
|---|---|---|
| `DailyGoalWorker`: avisos del límite diario | 15 min | `MainActivity`, y al fijar el primer límite |
| `DailyUsageSyncWorker`: paso del uso a la base de datos local | 12 h | `MainActivity` y el inicio de sesión |
| `DailyReminderWorker`: recordatorio diario | Una vez al día, a la hora elegida | Pantalla de Recordatorios |
| `VisualRestWorker`: aviso de descanso visual | 15 min (avisa cada 20 min de uso) | Pantalla de Intervenciones |

## Dónde se guarda cada dato

| Dato | Dónde | Por qué |
|---|---|---|
| Perfil, puntos, actividades, insignias, retos, NMP-Q, resumen diario de uso | Base de datos local, bajo `users/{uid}` | Versión de prueba: solo en el celular, en `files/equilibria-db.json`. Estructura en el [README de data](../../app/src/main/java/com/mhealt/app/data/README.md). |
| Aceptación del consentimiento | Celular (`ConsentPreference`) y la base de datos local (`users/{uid}.consent`) | Se acepta antes de iniciar sesión; queda el registro. Al darse de baja desde Perfil se borra del celular y en la base de datos local se marca la baja o se borran todos los datos. |
| Nombre preferido, edad y programa (datos iniciales) | Base de datos local (`users/{uid}`) y copia en el celular (`ProfileSetupPreference`) | Se guardan en la cuenta; la copia evita consultar la base de datos local al abrir y la usa el NMP-Q. |
| Límite diario (y el cambio pendiente para mañana), recordatorio, intervenciones, sonido de los avisos | Celular (`data/local/preferences`) | Configuración personal; no hace falta en el servidor. |
| Notas de las tareas de escribir | Celular (`data/local/TaskNoteStore`) | Son privadas: nunca salen del celular. |
| Uso por aplicación | No se guarda | Se calcula cada vez con las estadísticas de Android. Por privacidad, los nombres de otras apps no se suben. |

## Dónde poner código nuevo

| Quiero agregar… | Va en |
|---|---|
| Una pantalla de una sección que ya existe | `ui/<sección>/` |
| Una sección nueva | `ui/<sección>/` con su `Screen` y su `ViewModel`, y la ruta en `ui/navigation/AppNavigation.kt` |
| Una tarjeta o diálogo usado en varias secciones | `ui/components/` |
| Una regla de negocio (puntos, insignias, validaciones) | `domain/usecase/` |
| Un dato nuevo del dominio | `domain/model/` |
| Leer o guardar algo en la base de datos local | Interfaz en `domain/repository/`, fuente en `data/local/db/` e implementación en `data/repository/` |
| Una preferencia guardada en el celular | `data/local/preferences/` |
| Un cálculo con las estadísticas de Android | `monitoring/service/` |
| Una notificación o trabajo periódico | `notifications/` |
| Un cambio en el texto del consentimiento | `domain/model/consent/ConsentDocument.kt`, subiendo `VERSION` |

Recuerda documentar con KDoc lo que agregues, siguiendo la
[guía de documentación](../GUIA_DOCUMENTACION.md).

## Decisiones conocidas

- **Sin inyección de dependencias:** cada ViewModel crea sus repositorios y
  casos de uso. Es más simple para un prototipo, pero dificulta las pruebas.
- **Sin tema propio:** cada pantalla define sus colores al inicio del archivo.
- **Sin pruebas automáticas** por ahora. Las reglas de `domain` son las más
  fáciles de probar porque no dependen de Android.
