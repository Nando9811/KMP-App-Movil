# Publicar Equilibria (APK y Google Play)

Guía para generar el APK o el AAB firmados y publicar la app en Google Play.
Lo que va entre `< >` lo tiene que completar el equipo.

## 1. Crear la llave de firma (una sola vez)

La llave identifica a la app. **Si se pierde, no se puede actualizar la app**
con la misma identidad: guárdala (el `.jks` y las contraseñas) en un lugar
seguro y fuera del repositorio.

```bash
keytool -genkeypair -v -keystore equilibria-release.jks -alias equilibria \
  -keyalg RSA -keysize 2048 -validity 10000
```

(`keytool` viene con Android Studio: `/opt/android-studio/jbr/bin/keytool` en Linux.)

## 2. Decirle a Gradle dónde está la llave

Copia `keystore.properties.example` como `keystore.properties` en la raíz del
proyecto y completa los datos. Ese archivo, los `.jks`, los `.apk` y los `.aab`
están en `.gitignore`: **nunca se suben a Git**.

```properties
storeFile=equilibria-release.jks   # ruta desde la raíz del proyecto, o absoluta
storePassword=<contraseña>
keyAlias=equilibria
keyPassword=<contraseña>
```

También se pueden dar con variables de entorno (útil en CI):
`EQUILIBRIA_STORE_FILE`, `EQUILIBRIA_STORE_PASSWORD`, `EQUILIBRIA_KEY_ALIAS`,
`EQUILIBRIA_KEY_PASSWORD`. Sin ninguna de las dos, el release se compila **sin firmar**.

## 3. Subir la versión

En `app/build.gradle.kts`, antes de cada publicación:

- `versionCode`: súmale 1 (Play rechaza un número repetido).
- `versionName`: la versión visible (por ejemplo `0.13.0`), la misma del historial del README.

## 4. Compilar

| Para | Comando | Archivo |
|---|---|---|
| Instalar a mano en celulares (APK) | `sh ./gradlew :app:assembleRelease` | `app/build/outputs/apk/release/app-release.apk` |
| Google Play (AAB) | `sh ./gradlew :app:bundleRelease` | `app/build/outputs/bundle/release/app-release.aab` |

Comprobar la firma de un APK:

```bash
~/Android/Sdk/build-tools/36.0.0/apksigner verify --print-certs app/build/outputs/apk/release/app-release.apk
```

Para instalar el APK, el usuario debe permitir "Instalar apps desconocidas"
para el navegador o el gestor de archivos con el que lo abra.

## 5. Firebase: huellas SHA-1 (si no, falla el inicio de sesión con Google)

El inicio de sesión con Google solo funciona si la huella SHA-1 de la llave que
firmó la app está registrada en Firebase → Configuración del proyecto → Tus apps →
`com.mhealt.app` → *Agregar huella digital*. Hay que registrar **todas** las que se usen:

| Llave | Cómo obtener la SHA-1 |
|---|---|
| Depuración (Android Studio) | `keytool -list -v -keystore ~/.android/debug.keystore -alias androiddebugkey -storepass android` |
| Llave de publicación (APK a mano) | `keytool -list -v -keystore equilibria-release.jks -alias equilibria` |
| Firma de apps de Google Play | Play Console → Prueba y lanzamiento → Configuración → **Integridad de la app** → *Certificado de la clave de firma de apps* |

Con Google Play, la app que llega a los celulares la firma **Google** (firma de
apps de Play), no tu llave: sin esa SHA-1 en Firebase, el inicio de sesión falla
solo en la versión de Play. Después de agregar huellas, descarga de nuevo
`google-services.json` y reemplaza `app/google-services.json`.

## 6. Google Play Console

### Antes de empezar

- Cuenta de desarrollador de Google Play (pago único de 25 USD).
- **Cuentas personales nuevas:** Google exige una **prueba cerrada con al menos
  12 testers durante 14 días seguidos** antes de poder publicar en producción.
  Para un grupo cerrado basta con la prueba cerrada o la interna: los usuarios
  instalan desde el enlace de prueba y no hace falta pasar a producción.
- **Política de privacidad publicada en una URL pública** (ver
  [`POLITICA_PRIVACIDAD.md`](POLITICA_PRIVACIDAD.md); se puede publicar con
  GitHub Pages o cualquier página pública).

### Crear la app

1. *Crear app* → nombre **Equilibria**, idioma español (Latinoamérica), app, gratis.
2. **Ficha de Play Store:** descripción corta y completa, ícono de 512×512,
   gráfico de funciones de 1024×500 y al menos 2 capturas de pantalla del celular.
   El ícono está en `docs/branding/`.
3. **Contenido de la app** (Política → Contenido de la app):

| Sección | Respuesta |
|---|---|
| Política de privacidad | URL pública de `POLITICA_PRIVACIDAD.md` |
| Acceso a la app | Requiere iniciar sesión con Google: dar una cuenta de prueba a los revisores o explicar que basta cualquier cuenta de Google y aceptar el consentimiento |
| Anuncios | No contiene anuncios |
| Clasificación del contenido | Cuestionario IARC: categoría "Utilidad / productividad", sin violencia ni contenido sensible |
| Público objetivo | Solo **18 años o más** (la app acepta edades de 18 a 26 años) |
| App de noticias | No |
| Apps gubernamentales | No |
| Funciones financieras | Ninguna |
| Salud | No es un dispositivo médico; marcar bienestar digital si se pregunta |
| Seguridad de los datos | Ver la tabla de abajo |
| Eliminación de la cuenta | Dentro de la app: Perfil → Darme de baja → borrar mis datos. Fuera de la app: escribir al responsable (URL o correo de contacto de la política de privacidad) |

### Seguridad de los datos (Data safety)

- ¿Recoge o comparte datos? **Recoge: sí. Comparte con terceros: no.**
  (Firebase es un proveedor que procesa datos por cuenta de ustedes: no cuenta como "compartir".)
- ¿Cifrados en tránsito? **Sí** (Firebase usa HTTPS).
- ¿El usuario puede pedir que se borren? **Sí.**

| Tipo de dato (Play) | Qué es en Equilibria | Obligatorio | Para qué |
|---|---|---|---|
| Nombre | Nombre de Google y nombre con el que quiere que lo llamen | Sí | Funcionalidad de la app, administración de la cuenta |
| Dirección de correo | Correo de Google | Sí | Administración de la cuenta |
| Otra información personal | Edad, sexo y qué estudia | Sí | Funcionalidad de la app, análisis |
| Información sobre salud | Respuestas del NMP-Q | Sí | Funcionalidad de la app, análisis |
| Interacciones en la app | Avisos recibidos y abiertos, tareas, pausas, puntos, insignias, retos, configuración | Sí | Funcionalidad de la app, análisis |
| Otras acciones del usuario / apps instaladas | Minutos de uso por **tipo** de app (sin nombres) y del celular en total | Sí | Análisis |
| Diagnóstico | Versión de la app y de Android | Sí | Análisis |

No se recogen: ubicación, contactos, mensajes, fotos, audio, archivos, calendario,
identificadores publicitarios ni información financiera.

### Permisos que revisa Google

| Permiso | Qué responder |
|---|---|
| Acceso a datos de uso (`PACKAGE_USAGE_STATS`) | Se activa en los ajustes de Android. Es la función principal (bienestar digital): medir el tiempo de pantalla. El consentimiento lo explica antes de pedirlo. |
| Visibilidad de paquetes | Desde 0.13.0 la app **no** pide `QUERY_ALL_PACKAGES`: usa `<queries>` solo para las apps con ícono en el menú. No hay que llenar la declaración de "todos los paquetes". |
| Acceso a "No molestar" (`ACCESS_NOTIFICATION_POLICY`) | Opcional: solo para dejar pasar llamadas mientras se hace una tarea. |
| Notificaciones, vibración | Normales; no requieren declaración. |

### Subir la versión

1. Prueba y lanzamiento → **Prueba cerrada** (o **Prueba interna**) → *Crear versión*.
2. Aceptar la **firma de apps de Google Play** la primera vez.
3. Subir `app-release.aab`, escribir las notas de la versión y *Revisar y lanzar*.
4. Agregar los testers (correos o un Grupo de Google) y compartir el enlace de participación.
5. Registrar en Firebase la SHA-1 de la firma de apps de Play (paso 5) **antes** de que instalen.

## 7. Requisitos técnicos que ya cumple el proyecto

- `targetSdk = 36` y `compileSdk = 37`. Google Play exige que las apps nuevas y
  las actualizaciones apunten a una versión reciente de Android; revisa el
  requisito vigente en Play Console antes de cada publicación.
- AAB para Play y APK para instalación directa (`bundleRelease` / `assembleRelease`).
- Firma con llave propia, fuera de Git.
- Sin `QUERY_ALL_PACKAGES`.
- Copia de seguridad desactivada (`allowBackup="false"`).
- Release sin ofuscar (`isMinifyEnabled = false`): Firebase y Compose funcionan
  igual que en depuración. Si se activa, revisar `app/proguard-rules.pro` y probar todo el release.

## 8. Lista antes de publicar

- [ ] `versionCode` y `versionName` subidos y cambios anotados en los README.
- [ ] `sh ./gradlew :app:lintDebug` sin errores.
- [ ] Release probado en un celular real: inicio de sesión con Google, consentimiento,
      permisos, avisos, tareas y subida de datos.
- [ ] SHA-1 de depuración, publicación y Play registradas en Firebase.
- [ ] Reglas de Firestore publicadas.
- [ ] Política de privacidad publicada y enlazada en Play Console.
