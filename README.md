# Equilibria

Aplicación Android de bienestar digital para la autorregulación del uso del
smartphone (el proyecto y el paquete del código se llaman MHealt). Mide el uso real del celular, permite fijar un límite diario,
propone intervenciones saludables y motiva con una mascota virtual (un erizo),
puntos, insignias, racha y reto semanal. Incluye el Cuestionario de Nomofobia
(NMP-Q) al empezar y a los 14 días.

El proyecto usa **Kotlin Multiplatform**: la lógica está en el módulo `shared`
y la usan la app Android (`app`) y una versión de escritorio (`desktopApp`).
Ver [`KMP.md`](KMP.md).

> **Estado:** prototipo en desarrollo (versiones `0.x`).

| | |
|---|---|
| **Versión actual** | `0.14.0` en Android; el instalador de escritorio usa `1.0.0` (`packageVersion` en `desktopApp/build.gradle.kts`) |
| **Repositorio** | [github.com/Nando9811/KMP-App-Movil](https://github.com/Nando9811/KMP-App-Movil), rama `main` |
| **Nombre visible** | Equilibria (ícono: erizo blanco de perfil sobre fondo `#1E1B2E`) |
| **Paquete** | `com.mhealt.app` |
| **Android** | 8.0 o superior (API 26), dirigida a Android 16 (API 36) |

> `versionName = "0.14.0"` y `versionCode = 4` en `app/build.gradle.kts`.

## Funcionalidades

| Sección | Qué hace |
|---|---|
| Términos y privacidad | Resumen con casillas y documento completo antes de entrar; registro de la aceptación en Firestore; darse de baja desde Perfil, con opción de borrar los datos. |
| Acceso y perfil | Crear cuenta e iniciar sesión con Google; perfil con datos de Google y nombre del erizo. |
| Datos iniciales | Después del primer inicio de sesión: nombre, edad (18 a 26), qué estudia, límite diario y sonido de los avisos. Se pueden cambiar desde Perfil (salvo el límite, que se cambia en Objetivos). |
| Monitoreo | Tiempo de pantalla, encendidos de pantalla, apps más usadas y uso por franja del día, con historial de 7 días. |
| Límite diario | Límite de uso con avisos a 1 hora, a 30 minutos y al alcanzarlo. Un cambio de límite empieza a regir al día siguiente (para no hacer trampa con el día en curso); solo el primero rige de inmediato. |
| Avisos | Notificaciones flotantes con el erizo según el mensaje, que abren la app al pulsarlas, con sonido propio a elegir (Erizo, Campanita, Gotita, Melodía, el del celular o sin sonido). |
| Recordatorios | Hasta 3 recordatorios diarios a las horas elegidas. |
| Intervenciones | Pausas saludables con temporizador (1, 3 o 5 pts según la duración), respiración guiada con sonido de fondo (5 pts la primera del día) y descanso visual 20-20-20. |
| Mascota | Erizo (por defecto se llama *Púas*) cuyo ánimo depende del uso de hoy frente al límite. Al abrir Inicio entra con una animación corta y queda quieto: feliz salta y se sienta de frente, normal camina y se queda de pie, preocupado (faltan 30 minutos o menos) llega deprisa y tiembla, triste (límite alcanzado) camina despacio y se tumba aburrido. Con dos insignias se desbloquean el gato (*Michi*) y el perro (*Toby*). |
| Gamificación | Tareas del día, tareas personales, puntos (tope de 100 diarios), niveles, 14 insignias (cada una con su ícono) y racha con protector semanal (llama que crece con los días y calendario del mes). |
| Progreso | Resumen por día y semana, historial de actividades, nivel e insignias. |
| Tienda | Gorros, gafas, prendas y fondos para la mascota, comprados con puntos; gastar no baja el nivel. |
| NMP-Q | Cuestionario inicial obligatorio y final a los 14 días, con límite diario sugerido (si se acepta, rige desde el día siguiente). La edad y el programa se toman de los datos iniciales. |
| Reto semanal | Cumplir el límite 5 de 7 días; si se supera, propone bajar el límite un 5 %. |
| Respaldo de datos | Resumen diario de uso guardado en Firestore (solo totales). |

## Tecnologías

- **Kotlin** y **Jetpack Compose** con Material 3
- Arquitectura **MVVM** con capas `ui` → `domain` → `data`
- **Firebase Authentication** (Google) y **Cloud Firestore**
- **Credential Manager** para el inicio de sesión con Google
- **WorkManager** para tareas en segundo plano
- **SplashScreen** de AndroidX para la pantalla de inicio
- **UsageStatsManager** de Android para medir el uso
- Gradle 9.6 con Kotlin DSL, Android Gradle Plugin 9.5, JDK 17 o superior

## Cómo ejecutar el proyecto

1. Clona el repositorio:
   `git clone https://github.com/Nando9811/KMP-App-Movil.git`
2. Pide al equipo el archivo **`google-services.json`** del proyecto de
   Firebase (o descárgalo en *Consola de Firebase → Configuración del proyecto →
   Tus apps → Android*) y colócalo en `app/google-services.json`.
   **No lo subas al repositorio**: está en `.gitignore`.
3. Abre la carpeta del proyecto en Android Studio y espera la sincronización de
   Gradle. Usa el JDK que trae Android Studio.
4. Ejecuta la app en un emulador o celular con Android 8.0 o superior.
5. En el celular, activa el **acceso a datos de uso** para Equilibria
   (*Ajustes → Acceso a datos de uso*). Sin ese permiso no hay monitoreo.

Desde la terminal, en Linux o macOS:

```bash
./gradlew :app:assembleDebug
```

La versión de escritorio se abre con `./gradlew :desktopApp:run`.

## Generar los ejecutables

| Plataforma | Comando | Resultado |
|---|---|---|
| Android (APK de prueba) | `./gradlew :app:assembleDebug` | `app/build/outputs/apk/debug/app-debug.apk` |
| Linux (instalador `.deb`) | `./gradlew :desktopApp:packageDeb` | `desktopApp/build/compose/binaries/main/deb/` |
| Linux (portable, sin instalar) | `./gradlew :desktopApp:createDistributable` | `desktopApp/build/compose/binaries/main/app/Equilibria/` (se abre con `bin/Equilibria`) |
| Windows (`.msi`) | `gradlew.bat :desktopApp:packageMsi` | `desktopApp/build/compose/binaries/main/msi/` |
| macOS (`.dmg`) | `./gradlew :desktopApp:packageDmg` | `desktopApp/build/compose/binaries/main/dmg/` |

- Cada instalador de escritorio se genera **solo en su sistema**: el `.msi` en
  Windows, el `.dmg` en macOS y el `.deb` en Linux.
- El APK de prueba se instala en cualquier celular (activando la instalación de
  apps de origen desconocido), pero no sirve para Google Play. Para el APK o AAB
  firmados se necesita `keystore.properties` (ver abajo).
- Los instaladores de escritorio necesitan un JDK que incluya **`jpackage`**. El
  JDK de Android Studio (`jbr`) no lo trae y la compilación falla con
  *'jpackage' is missing*. En ese caso, indica a Gradle un JDK completo
  (versión 25, que pide `gradle/gradle-daemon-jvm.properties`):

  ```bash
  ./gradlew :desktopApp:packageDeb \
    -Porg.gradle.java.installations.auto-detect=false \
    -Porg.gradle.java.installations.paths=/ruta/al/jdk-25
  ```

- La carpeta `ejecutables/` sirve para reunir los archivos generados y está en
  `.gitignore`: los ejecutables no se suben al repositorio.

Para generar el APK o el AAB firmados y publicar en Google Play, ver
[`docs/publicacion/PUBLICACION.md`](docs/publicacion/PUBLICACION.md) (llave de firma,
huellas SHA-1 en Firebase, Play Console y seguridad de los datos). La política de
privacidad está en [`docs/publicacion/POLITICA_PRIVACIDAD.md`](docs/publicacion/POLITICA_PRIVACIDAD.md).

## Permisos

| Permiso | Para qué |
|---|---|
| `PACKAGE_USAGE_STATS` | Medir el tiempo de uso. El usuario lo activa en los ajustes del sistema. |
| `<queries>` (apps con ícono) | Nombre, ícono y tipo de las apps más usadas. Desde 0.13.0 reemplaza a `QUERY_ALL_PACKAGES`, que Google Play restringe. |
| `VIBRATE` | Vibración de los avisos con los toques y la fuerza elegidos. |
| `ACCESS_NOTIFICATION_POLICY` | Opcional: dejar pasar solo llamadas mientras se hace una tarea. |
| `POST_NOTIFICATIONS` | Avisos de límite, recordatorios y descanso visual (Android 13 o superior). |

## Estructura del código

Todo el código está en `app/src/main/java/com/mhealt/app/`. Cada carpeta
principal tiene su propio README con el detalle, y
[`docs/architecture/OVERVIEW.md`](docs/architecture/OVERVIEW.md) explica cómo
encajan las capas.

| Carpeta | Contenido |
|---|---|
| [`data/`](app/src/main/java/com/mhealt/app/data/README.md) | Firebase, Google, configuración guardada en el celular (`local/preferences/`) y resumen diario de uso (`device/`). Modelo de datos de Firestore. |
| [`domain/`](app/src/main/java/com/mhealt/app/domain/README.md) | Modelos, contratos y casos de uso. Reglas de puntos, racha, insignias, reto y NMP-Q. |
| [`monitoring/`](app/src/main/java/com/mhealt/app/monitoring/README.md) | Cálculo del uso del celular con las estadísticas de Android. |
| [`notifications/`](app/src/main/java/com/mhealt/app/notifications/README.md) | Avisos de límite, recordatorios y descanso visual. |
| [`sync/`](app/src/main/java/com/mhealt/app/sync/README.md) | Respaldo del uso diario en Firestore. |
| [`ui/`](app/src/main/java/com/mhealt/app/ui/README.md) | Una carpeta por sección de la app (pantallas y ViewModel juntos), componentes compartidos y navegación. |
| `MainActivity.kt` | Punto de entrada: crea los canales de notificación, programa los trabajos en segundo plano y abre la navegación. |

Otros archivos:

- `app/src/main/res/drawable/`: dibujos vectoriales del erizo (`erizo_feliz`,
  `erizo_normal`, `erizo_triste` y los cuadros de la animación `erizo_paso_*`,
  `erizo_paso_triste_*`, `erizo_salto`) y la figura del ícono
  (`ic_launcher_foreground.xml`) y su versión pequeña para las notificaciones
  (`ic_notification.xml`).
- `app/src/main/res/raw/`: sonidos propios de los avisos (`sonido_erizo`,
  `sonido_campanita`, `sonido_gotita`, `sonido_melodia`), generados para la app.
- `app/src/main/res/values/themes.xml`: tema de la app y de la pantalla de
  inicio (fondo del ícono con el erizo), que da paso a la intro animada
  (`ui/splash/SplashIntro.kt`).
- `app/src/main/res/mipmap-anydpi-v26/`: ícono adaptativo de la app (fondo
  `values/ic_launcher_background.xml`, erizo de perfil y versión monocromática
  para los íconos temáticos de Android 13).
- `app/src/main/res/xml/data_extraction_rules.xml`: excluye todos los datos de
  la copia en la nube y del paso a otro celular (Android 12 o superior).
- `docs/branding/`: ícono para Google Play (`equilibria-icon-512.png`, 512 x 512
  px, PNG de 32 bits) y su fuente en SVG (`equilibria-icon.svg`).
- `CONTRIBUTING.md`: ramas, commits y flujo de trabajo.
- [`docs/GUIA_DOCUMENTACION.md`](docs/GUIA_DOCUMENTACION.md): cómo documentar
  el código (KDoc), plantillas por tipo de archivo y lista de revisión.
- `app/Module.md`: descripción del módulo y de cada paquete para Dokka.

## Documentación del código

Cada clase y función está documentada con KDoc. Para verla como sitio web
(generado con [Dokka](https://kotlinlang.org/docs/dokka-introduction.html)):

```bash
sh ./gradlew :app:dokkaGenerate
```

Luego abre `app/build/dokka/html/index.html` en el navegador. Las reglas para
escribir la documentación están en la
[guía de documentación](docs/GUIA_DOCUMENTACION.md).

## Versiones

Se usa **versionado semántico** con versión `0.x` mientras la app sea un
prototipo:

```
0 . MENOR . PARCHE
│     │       └─ sube al corregir errores o textos
│     └───────── sube al agregar una funcionalidad
└─────────────── pasa a 1 con la primera versión estable
```

- Antes de la `1.0.0` se pueden usar sufijos: `0.12.0-beta.1` para pruebas
  y `1.0.0-rc.1` para la candidata a versión final.
- `versionName` (en `app/build.gradle.kts`) es la versión visible;
  `versionCode` es un número que debe subir en 1 con cada APK que se entregue.
- Cada versión se marca en `main` con una etiqueta de git: `v0.11.0`.
- En el código, cada archivo indica con `@since` en su KDoc la versión en la
  que se agregó, y el README de cada carpeta lista qué cambió en cada versión.

### Historial

Los cambios de cada versión están en el historial de commits del repositorio y
en la tabla de versiones del README de cada carpeta.

## Seguridad y datos

- No subas `google-services.json`, `local.properties`, archivos `.jks` o
  `.keystore`, tokens ni contraseñas.
- El resumen de uso que se guarda en Firestore contiene solo totales; los
  nombres de otras aplicaciones nunca salen del celular.
- Las respuestas del NMP-Q se guardan una sola vez y el usuario no ve su
  nivel.
- Nadie entra a la app sin aceptar los términos y la privacidad vigentes
  (`ConsentDocument.VERSION`). Si se cambia ese texto, hay que subir esa versión
  para que todos lo vuelvan a aceptar.
- La copia de seguridad de Android está desactivada (`allowBackup="false"` y
  `data_extraction_rules.xml`): la configuración, las notas y la aceptación de los
  términos no se copian a la nube ni a otro celular.
