# Equilibria en Kotlin Multiplatform

## Módulos
| Módulo | Qué tiene |
|---|---|
| `shared` | Lógica compartida en `shared/src/commonMain`: `domain` (modelos, reglas, casos de uso, interfaces de repositorios) y `data/memory` (repositorios en memoria, sin base de datos). Incluye el catálogo de mindfulness (`domain/model/mindfulness`) y la elección de la tarea según la hora (`SuggestMindfulnessTaskUseCase`), con pruebas en `commonTest`. |
| `app` | App Android. Usa `shared`. Versión de prueba: su capa `data` guarda todo en el celular (`data/local/db`), sin Firebase. |
| `desktopApp` | App de escritorio con Compose Multiplatform. Usa `shared` con repositorios en memoria. |

## Cómo ejecutar
- Escritorio: `./gradlew :desktopApp:run`
- Instalador de escritorio: `./gradlew :desktopApp:packageDistributionForCurrentOS`
  (`.deb` en Linux, `.msi`/`.exe` en Windows, `.dmg` en macOS; cada uno solo en su sistema).
  Los de Windows se pueden generar con GitHub Actions (`.github/workflows/windows.yml`).
  Necesita un JDK con `jpackage`; el de Android Studio no lo trae.
- Escritorio portable, sin instalar: `./gradlew :desktopApp:createDistributable`
- Android: igual que antes (Run 'app' en Android Studio) o `./gradlew :app:assembleDebug`.

Ver la sección *Generar los ejecutables* del [README](README.md#generar-los-ejecutables)
para las rutas de salida y cómo indicar el JDK.

## Base de datos
El escritorio no guarda nada: los datos se pierden al cerrar. Para conectar una base de datos,
escribe una clase que implemente la interfaz (por ejemplo `ProgressRepository`) y pásala en
`AppState` en lugar de la versión `InMemory...`.

## Web (más adelante)
El código compartido ya está en `shared/src/commonMain`. `shared` tiene un solo
destino, `jvm()`, y por eso `commonMain` se compila como JVM y puede usar
`java.time`. Para web:
1. Cambiar `java.time` por `kotlinx-datetime` (y `java.util.UUID` y
   `System.currentTimeMillis` por sus equivalentes de Kotlin común).
2. Agregar el destino `wasmJs()`.
