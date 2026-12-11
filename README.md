# Equilibria

Aplicación Android de bienestar digital para la autorregulación del uso del
smartphone (el proyecto y el paquete del código se llaman MHealt). Mide el uso real del celular, permite fijar un límite diario,
propone intervenciones saludables y motiva con una mascota virtual (un erizo),
puntos, insignias, racha y reto semanal.

> **Versión de prueba:** no se conecta a Firebase ni a ningún servidor y no usa
> el inicio de sesión con Google. Hay una única *cuenta de prueba* y todos los
> datos se guardan en el celular, en `files/equilibria-db.json` (ver
> [`data/local/db`](app/src/main/java/com/mhealt/app/data/local/db/)).
> Desinstalar la app borra todo. Incluye el Cuestionario de Nomofobia
(NMP-Q) al empezar y a los 14 días.

El proyecto usa **Kotlin Multiplatform**: la lógica está en el módulo `shared`
y la usan la app Android (`app`) y una versión de escritorio (`desktopApp`).
Ver [`KMP.md`](KMP.md).

> **Estado:** prototipo en desarrollo (versiones `0.x`).

| | |
|---|---|
| **Versión actual** | `0.16.0` en Android (versión de prueba, sin Firebase); el instalador de escritorio usa `1.0.0` (`packageVersion` en `desktopApp/build.gradle.kts`) |
| **Repositorio** | [github.com/Nando9811/KMP-App-Movil](https://github.com/Nando9811/KMP-App-Movil), rama `main` |
| **Nombre visible** | Equilibria (ícono: erizo blanco de perfil sobre fondo `#1E1B2E`) |
| **Paquete** | `com.mhealt.app` |
| **Android** | 8.0 o superior (API 26), dirigida a Android 16 (API 36) |

> `versionName = "0.16.0"` y `versionCode = 6` en `app/build.gradle.kts`.

## Funcionalidades

| Sección | Qué hace |
|---|---|
| Términos y privacidad | Resumen con casillas y documento completo antes de entrar; registro de la aceptación en el celular; darse de baja desde Perfil, con opción de borrar los datos. |
| Acceso y perfil | Crear la cuenta de prueba y entrar con ella (sin Google ni contraseña); perfil y nombre del erizo. |
| Datos iniciales | Después del primer inicio de sesión: nombre, edad (18 a 26), qué estudia, límite diario y sonido de los avisos. Se pueden cambiar desde Perfil (salvo el límite, que se cambia en Objetivos). |
| Monitoreo | Tiempo de pantalla, encendidos de pantalla, apps más usadas y uso por franja del día, con historial de 7 días. |
| Límite diario | Límite de uso con avisos a 1 hora, a 30 minutos y al alcanzarlo. Un cambio de límite empieza a regir al día siguiente (para no hacer trampa con el día en curso); solo el primero rige de inmediato. |
| Avisos | Notificaciones flotantes con el erizo según el mensaje, que abren la app al pulsarlas, con sonido propio a elegir (Erizo, Campanita, Gotita, Melodía, el del celular o sin sonido). |
| Recordatorios | Hasta 3 recordatorios diarios a las horas elegidas. |
| Mindfulness en movimiento | Nueva opción en Objetivos (0.16.0). 40 tareas de atención plena con movimiento ligero en seis grupos: escaneo corporal, yoga, tai chi, estiramientos, relajación muscular y limpieza u hogar. Cada tarea es una tarjeta con su logo y nombre (como las insignias); al tocarla muestra duración, momento del día, instrucciones paso a paso e *Iniciar*, que abre la pantalla completa fijada durante el tiempo promedio de la tarea. Recordatorio activable con frecuencia a elegir (30 min a 4 h, solo de 7:00 a 22:00): la notificación sugiere una tarea al azar acorde al momento del día (más activas en la mañana, más tranquilas en la noche) y al tocarla abre esa tarea. No suma puntos; registra las tareas hechas hoy y en total. |
| Intervenciones | Pausas saludables con temporizador (1, 3 o 5 pts según la duración), respiración guiada con sonido de fondo (5 pts la primera del día) y descanso visual 20-20-20. |
| Mascota | Erizo (por defecto se llama *Púas*) cuyo ánimo depende del uso de hoy frente al límite. Al abrir Inicio entra con una animación corta y queda quieto: feliz salta y se sienta de frente, normal camina y se queda de pie, preocupado (faltan 30 minutos o menos) llega deprisa y tiembla, triste (límite alcanzado) camina despacio y se tumba aburrido. Con dos insignias se desbloquean el gato (*Michi*) y el perro (*Toby*). |
| Gamificación | Tareas del día, tareas personales, puntos (tope de 100 diarios), niveles, 14 insignias (cada una con su ícono) y racha con protector semanal (llama que crece con los días y calendario del mes). |
| Progreso | Resumen por día y semana, historial de actividades, nivel e insignias. |
| Tienda | Gorros, gafas, prendas y fondos para la mascota, comprados con puntos; gastar no baja el nivel. |
| NMP-Q | Cuestionario inicial obligatorio y final a los 14 días, con límite diario sugerido (si se acepta, rige desde el día siguiente). La edad y el programa se toman de los datos iniciales. |
| Reto semanal | Cumplir el límite 5 de 7 días; si se supera, propone bajar el límite un 5 %. |
| Datos locales | Todo se guarda en una base de datos local del celular (archivo JSON) con la misma estructura de documentos que usaba Firestore. |

## Tecnologías

- **Kotlin** y **Jetpack Compose** con Material 3
- Arquitectura **MVVM** con capas `ui` → `domain` → `data`
- Base de datos local en JSON (`LocalFirestore`), con la misma forma de uso
  que Cloud Firestore para poder volver a conectarlo más adelante
- **WorkManager** para tareas en segundo plano
- **SplashScreen** de AndroidX para la pantalla de inicio
- **UsageStatsManager** de Android para medir el uso
- Gradle 9.6 con Kotlin DSL, Android Gradle Plugin 9.5, JDK 17 o superior

## Cómo ejecutar el proyecto

1. Clona el repositorio:
   `git clone https://github.com/Nando9811/KMP-App-Movil.git`
2. Abre la carpeta del proyecto en Android Studio y espera la sincronización de
   Gradle. Usa el JDK que trae Android Studio.
3. Ejecuta la app en un emulador o celular con Android 8.0 o superior.
4. En el celular, activa el **acceso a datos de uso** para Equilibria
   (*Ajustes → Acceso a datos de uso*). Sin ese permiso no hay monitoreo.
5. En la bienvenida toca **Crear cuenta → Crear cuenta de prueba**. Las
   siguientes veces usa **Iniciar sesión → Entrar con la cuenta de prueba**.

Desde la terminal, en Linux o macOS:

```bash
./gradlew :app:assembleDebug
```

La versión de escritorio se abre con `./gradlew :desktopApp:run`.

## Ejecutables

| Archivo | Plataforma | Cómo instalarlo |
|---|---|---|
| `Equilibria-0.16.0-prueba-android.apk` | Android 8.0 o superior | Copiarlo al celular, abrirlo y permitir la instalación de apps de origen desconocido. |
| `Equilibria-1.0.0-windows.exe` | Windows 10 u 11 (64 bits) | Doble clic y seguir el asistente. |
| `Equilibria-1.0.0-windows.msi` | Windows 10 u 11 (64 bits) | Igual que el `.exe`; formato de Windows Installer, útil para instalar en varios equipos. |
| `equilibria_1.0.0_amd64.deb` | Debian, Ubuntu y derivados | `sudo apt install ./equilibria_1.0.0_amd64.deb` |
| `Equilibria-linux-portable.tar.gz` | Cualquier Linux de 64 bits | Descomprimir y abrir `Equilibria/bin/Equilibria`, sin instalar. |

**En Windows:**

- El `.exe` y el `.msi` instalan lo mismo; basta con uno de los dos. Incluyen su
  propio Java, así que no hace falta instalar nada más.
- Se instalan para el usuario actual, sin permisos de administrador, y crean un
  acceso directo en el escritorio y en el menú Inicio (grupo *Equilibria*). El
  asistente deja elegir la carpeta.
- Como los instaladores no están firmados, Windows SmartScreen puede mostrar
  *Windows protegió su PC*: tocar **Más información → Ejecutar de todas formas**.
- Para desinstalar: *Configuración → Aplicaciones → Equilibria → Desinstalar*.
- La versión de escritorio guarda los datos solo mientras está abierta (usa
  los repositorios en memoria de `shared`).

**Dónde conseguirlos:** los ejecutables no se suben al repositorio (la carpeta
`ejecutables/` está en `.gitignore`). Los de Windows se descargan de la última
ejecución del workflow *Instaladores de Windows* en la pestaña *Actions* de
GitHub (artefacto *Equilibria-windows*), o con:

```bash
gh run download -R Nando9811/KMP-App-Movil -n Equilibria-windows
```

Los demás se generan con los comandos de la sección siguiente.

## Generar los ejecutables

| Plataforma | Comando | Resultado |
|---|---|---|
| Android (APK de prueba) | `./gradlew :app:assembleDebug` | `app/build/outputs/apk/debug/app-debug.apk` |
| Linux (instalador `.deb`) | `./gradlew :desktopApp:packageDeb` | `desktopApp/build/compose/binaries/main/deb/` |
| Linux (portable, sin instalar) | `./gradlew :desktopApp:createDistributable` | `desktopApp/build/compose/binaries/main/app/Equilibria/` (se abre con `bin/Equilibria`) |
| Windows (`.msi` y `.exe`) | En Windows: `gradlew.bat :desktopApp:packageMsi :desktopApp:packageExe`. Desde otro sistema: GitHub Actions (ver abajo) | `desktopApp/build/compose/binaries/main/msi/` y `exe/` |
| macOS (`.dmg`) | `./gradlew :desktopApp:packageDmg` | `desktopApp/build/compose/binaries/main/dmg/` |

- Cada instalador de escritorio se genera **solo en su sistema**: el `.msi` en
  Windows, el `.dmg` en macOS y el `.deb` en Linux.
- **Windows sin tener Windows:** el workflow
  [`.github/workflows/windows.yml`](.github/workflows/windows.yml) compila el
  `.msi` y el `.exe` en una máquina Windows de GitHub. Se lanza en GitHub →
  *Actions* → *Instaladores de Windows* → *Run workflow* (o con
  `gh workflow run windows.yml`), y también al subir una etiqueta `v*`. Los
  instaladores quedan como artefacto *Equilibria-windows* de esa ejecución.
- Los instaladores de Windows usan el ícono `desktopApp/icons/equilibria.ico`,
  crean acceso directo en el escritorio y en el menú Inicio, y se instalan para
  el usuario actual (no piden permisos de administrador). Como no están firmados,
  Windows SmartScreen puede avisar al abrirlos: *Más información → Ejecutar de
  todas formas*.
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


Para generar el APK o el AAB firmados, ver
[`docs/publicacion/PUBLICACION.md`](docs/publicacion/PUBLICACION.md) (llave de firma
y, si más adelante se publica en Google Play, Play Console y seguridad de los datos). La política de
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
| [`data/`](app/src/main/java/com/mhealt/app/data/README.md) | Base de datos local (`local/db/`), configuración guardada en el celular (`local/preferences/`) y resumen diario de uso (`device/`). Modelo de datos. |
| [`domain/`](app/src/main/java/com/mhealt/app/domain/README.md) | Modelos, contratos y casos de uso. Reglas de puntos, racha, insignias, reto y NMP-Q. |
| [`monitoring/`](app/src/main/java/com/mhealt/app/monitoring/README.md) | Cálculo del uso del celular con las estadísticas de Android. |
| [`notifications/`](app/src/main/java/com/mhealt/app/notifications/README.md) | Avisos de límite, recordatorios, descanso visual y sugerencias de mindfulness. |
| [`sync/`](app/src/main/java/com/mhealt/app/sync/README.md) | Guarda en la base local el uso de cada día terminado y la analítica de uso. |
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

- No subas `local.properties`, archivos `.jks` o
  `.keystore`, tokens ni contraseñas.
- La versión de prueba no envía nada por internet: todos los datos quedan en
  el celular. El resumen de uso guarda solo totales, sin nombres de apps.
- Las respuestas del NMP-Q se guardan una sola vez y el usuario no ve su
  nivel.
- Nadie entra a la app sin aceptar los términos y la privacidad vigentes
  (`ConsentDocument.VERSION`). Si se cambia ese texto, hay que subir esa versión
  para que todos lo vuelvan a aceptar.
- La copia de seguridad de Android está desactivada (`allowBackup="false"` y
  `data_extraction_rules.xml`): la configuración, las notas y la aceptación de los
  términos no se copian a la nube ni a otro celular.
