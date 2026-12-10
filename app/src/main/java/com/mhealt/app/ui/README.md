# ui — Pantallas, navegación y estado

Interfaz de la app hecha con **Jetpack Compose** y Material 3. Sigue el patrón
**MVVM**: cada pantalla observa el estado (`StateFlow`) de un ViewModel, y el
ViewModel llama a los casos de uso de `domain`.

```
Pantalla (Composable) ──eventos──▶ ViewModel ──▶ domain/usecase
        ▲                              │
        └──── uiState (StateFlow) ◀────┘
```

## Estructura

La carpeta está organizada **por funcionalidad**: cada sección de la app tiene
su carpeta con sus pantallas y su ViewModel juntos. Así, para cambiar una
sección, todo lo que hace falta está en un solo lugar.

| Carpeta | Contenido |
|---|---|
| `navigation/` | Navegación raíz (consentimiento, acceso o app) y navegación principal con la barra inferior. |
| `components/` | Tarjetas y diálogos que se reutilizan, con el ViewModel propio de las tarjetas que lo necesitan. |
| `splash/`, `consent/`, `auth/`, `setup/`, `questionnaire/`, `home/`, `monitoring/`, `goals/`, `interventions/`, `progress/`, `shop/`, `profile/` | Una carpeta por sección (ver la tabla de abajo). |

## Navegación

Al abrir la app, `MainActivity` muestra la pantalla de inicio del sistema
(`Theme.Equilibria.Starting`: fondo `#1E1B2E` con el erizo) y enseguida la intro
animada **`SplashIntro`** (2,4 s): el erizo saca las patas, camina y aparece el
nombre *Equilibria*. La intro va encima de `RootNavigation`, que se carga debajo
mientras tanto, y se desvanece al terminar. Solo sale una vez por apertura y se
salta si el celular tiene las animaciones desactivadas. El permiso de
notificaciones se pide después de la intro.

**`RootNavigation`** decide qué se muestra al abrir la app:

```
consent (ConsentScreen) ──acepta──▶ auth      (solo si no aceptó la versión vigente)
   │  └─ "Leer el documento completo" → consent_document (ConsentDocumentScreen)
   └─ no acepta → se cierra la app

auth (WelcomeScreen) ──sesión iniciada──▶ main   (sube la aceptación con ConsentSync)
                                           └─ QuestionnaireGate
                                                ├─ sin NMP-Q inicial → QuestionnaireScreen
                                                └─ con NMP-Q inicial → AppNavigation
```

Al iniciar o cerrar sesión se borra la pantalla anterior del historial, así el
botón Atrás no vuelve a la bienvenida ni a pantallas privadas.

**`AppNavigation`** tiene la barra inferior con 5 secciones:

| Pestaña | Ruta | Pantalla | Subpantallas |
|---|---|---|---|
| Inicio | `home` | `HomeScreen` | — |
| Monitoreo | `monitoring` | `MonitoringPagerScreen` | Pestañas *Tiempo*, *Activaciones* y *Apps y horarios* |
| Objetivos | `goals` | `GoalsScreen` | Límite diario (`DailyGoalScreen`), `reminders` (`RemindersScreen`), `interventions` (`InterventionsScreen`) |
| Progreso | `progress` | `ProgressScreen` | Pestañas *Resumen*, *Actividades* y *Mascota* |
| Perfil | `profile` | `ProfileRoute` → `ProfileScreen` | `consent_document` (`ConsentDocumentScreen`) |

## Secciones

| Carpeta | Pantallas | ViewModel | Qué muestra |
|---|---|---|---|
| `splash/` | `SplashIntro` | — | Intro animada al abrir la app: el erizo camina y aparece el nombre. |
| `consent/` | `ConsentScreen`, `ConsentDocumentScreen`, `ConsentSync` | — (guarda en `ConsentPreference`) | Resumen del consentimiento con casillas, documento completo y subida de la aceptación a la base de datos local. |
| `setup/` | `ProfileSetupGate`, `ProfileSetupScreen`, `ProfileSetupRoute` | `ProfileSetupViewModel` | Datos iniciales después del primer inicio de sesión: nombre, edad, sexo, qué estudia y límite diario. Desde Perfil (Mis datos) se abre para editar, sin el límite. El sonido de los avisos se elige en Perfil → Ajustes de la app. |
| `auth/` | `AuthRoute`, `WelcomeScreen` | `AuthViewModel` (se crea con `AuthViewModelFactory`) | Bienvenida, crear la cuenta de prueba o entrar con ella. El mismo ViewModel cierra la sesión desde Perfil. |
| `questionnaire/` | `QuestionnaireGate`, `QuestionnaireScreen` | `QuestionnaireViewModel` | NMP-Q inicial obligatorio, aviso del final a los 14 días y límite sugerido. |
| `home/` | `HomeScreen` | `HomeViewModel` | El erizo y su ánimo, racha, reto semanal, tareas del día y tareas personales. |
| `monitoring/` | `MonitoringPagerScreen`, `MonitoringScreen`, `ScreenFrequencyScreen`, `AppUsageScreen`, `MonitoringComponents` | `MonitoringViewModel` | Uso por día con historial de 7 días, encendidos de pantalla, apps más usadas y franjas. |
| `goals/` | `GoalsScreen`, `DailyGoalScreen`, `reminders/RemindersScreen` | — (leen y guardan las preferencias directamente) | Límite diario y hasta 3 recordatorios diarios. |
| `interventions/` | `InterventionsScreen`, `HealthyBreaksDialog`, `GuideBreathingDialog`, `VisualRestDialog` | — | Pausas saludables con temporizador (1, 3 o 5 pts según la duración), respiración guiada con sonido de fondo (5 pts la primera del día) y descanso visual. |
| `progress/` | `ProgressScreen`, `SummaryTab`, `ActivitiesTab`, `PetTab` | `ProgressViewModel` (Actividades y Mascota), `SummaryViewModel` (Resumen) | Resumen por día y semana, historial de actividades, nivel, insignias y acceso a la tienda. |
| `shop/` | `ShopScreen` | `ShopViewModel` | Tienda: elegir mascota (erizo, gato o perro, estos dos con insignia) y comprar o ponerse gorros, gafas, prendas y fondos con los puntos. |
| `profile/` | `ProfileRoute`, `ProfileScreen` | `ProfileViewModel` | Datos de la cuenta de prueba, nombre del erizo, estado de permisos, intervenciones activas, NMP-Q, consentimiento, baja de la cuenta y cierre de sesión. |

Las pantallas con sufijo `Route` conectan el ViewModel y las acciones (abrir
ajustes, cerrar sesión); la pantalla `Screen` solo dibuja lo que recibe.

## Componentes (`components/`)

| Componente | Dónde se usa |
|---|---|
| `PetCard` | Inicio: el erizo con su ánimo, mensaje, uso frente al límite y puntos (antes `MichiCard`). |
| `AnimatedPet` + `petImage` | `AnimatedPet`: animación de entrada del erizo según su ánimo, que termina en la pose fija (Inicio). `petImage`: la pose fija de cada ánimo (Progreso → Mascota). |
| `StreakCard` + `StreakViewModel` | Inicio y Progreso → Mascota. Cada pantalla crea su propia instancia. |
| `WeeklyChallengeCard` + `WeeklyChallengeViewModel` | Inicio. |
| `DailyTasksCard` + `TaskIcon` | Inicio: las 5 tareas del día en tarjetas con ícono y título; al tocar una se ve qué hacer, con botones para realizarla, cambiarla y escribir la nota. |
| `PersonalTasksCard` | Inicio: registrar hasta 3 tareas personales. |
| `TaskNoteDialog` | Nota opcional en las tareas de escribir (guardada solo en el celular). |
| `PetNameDialog` | Progreso → Mascota y Perfil (y sola al ganar *Primer paso*): poner nombre a la mascota. |
| `PetArt` | Dibujos de cada mascota (`spritesOf`), dibujo de cada accesorio (`cosmeticDrawable`), dónde va cada accesorio en cada pose, `PetPortrait` (mascota en círculo con su fondo) y `petBitmap` (imagen para notificaciones). |
| `BadgeIcon` | Ícono de cada insignia según lo que premia; las de mascota muestran al gato y al perro. |

## ViewModels

Los ViewModels que necesitan el `Context` (para leer el uso del celular o las
preferencias) heredan de `AndroidViewModel`. Todos crean sus repositorios y
casos de uso directamente, porque la app no usa inyección de dependencias.

## Dónde poner un archivo nuevo

- Pantalla o ViewModel de una sección que ya existe → en la carpeta de esa sección.
- Sección nueva → carpeta nueva con su `Screen` y su `ViewModel`, y la ruta en `navigation/AppNavigation.kt`.
- Tarjeta o diálogo que se usa en más de una sección → `components/`.

## Convenciones

- El trabajo pesado (la base de datos local, estadísticas de uso) se hace con
  `withContext(Dispatchers.IO)` dentro de `viewModelScope`.
- Las pantallas vuelven a cargar sus datos al volver al frente con
  `LifecycleEventEffect(Lifecycle.Event.ON_RESUME)`.
- Los mensajes cortos se muestran una vez con `Snackbar` y luego se limpian
  del estado.
- No hay tema propio: cada pantalla define sus colores al inicio del archivo, y
  `MainActivity` aplica `MaterialTheme` con la paleta clara por defecto.

## Historial por versión

Qué se agregó o cambió en esta carpeta en cada versión (ver el historial
completo en el [README general](../../../../../../../../README.md#versiones)).

| Versión | Agregado | Modificado |
|---|---|---|
| `0.14.0` | `components/RelaxSoundPlayer` (`RelaxSoundEffect`: sonido de relajación en bucle con entrada y salida suaves, vista previa en Ajustes) | `AppNavigation`: las pestañas no guardan ni restauran su estado (vuelven a su pantalla principal). `RemindersScreen` e `InterventionsScreen` guardan cada cambio sin botón; `GoalsScreen` los relee al volver. `GuidedBreathingDialog` usa el sonido continuo en lugar de un sonido por fase; `FocusSessionScreen` acepta un sonido de fondo con botón para silenciarlo (descanso visual). `SettingsScreen`: sección "Sonidos de relajación". |
| `0.13.0` | `components/AnimatedPet` (animación del erizo por ánimo, `petImage`); `setup/` (datos iniciales); `shop/` (`ShopScreen`, `ShopViewModel`: tienda de accesorios y elección de mascota); `components/PetArt` (`PetSprites`, `PetPortrait`, `CosmeticOverlay`, `petBitmap`); `components/BadgeIcon` (ícono de cada insignia); `components/TaskIcon` (ícono de cada tarea del día); `settings/SettingsScreen` (Perfil → Configuración: sonido y volumen, animación de la mascota, vibración, modo concentración y permisos); `components/TaskFocusScreen` (tarea en pantalla completa con el tiempo restante) | `RootNavigation`: `ProfileSetupGate` antes del NMP-Q; `QuestionnaireScreen`: no vuelve a pedir edad ni programa; Objetivos: confirma que el límite nuevo rige desde mañana y muestra el pendiente; reto semanal y sugerencia del NMP-Q avisan que el cambio rige mañana; Perfil: datos personales editables y sonido de los avisos; Inicio saluda con el nombre elegido; `MichiCard` → `PetCard`, con el erizo animado; Progreso, Bienvenida y Perfil muestran el erizo en lugar del gato; textos dicen *erizo* en lugar de *gato* `WeeklyChallengeCard` más visual (círculos por día y barra); `WeeklyChallengeViewModel` guarda la decisión antes de pedir el cambio de límite. `MonitoringViewModel` y pantallas: semana de lunes a domingo fija, *Volver a hoy*, cada día con su límite. `SummaryTab`/`SummaryViewModel`: límite de cada día. `HealthyBreaksCard`: una pausa = un registro. `QuestionnaireViewModel`: sin conexión no deja pasar sin el inicial. `ProfileScreen`: ajuste *Animación de la mascota*; al cerrar sesión se cancelan los recordatorios. `AnimatedPet`: ánimo confundido y respeta el ajuste.; `AnimatedPet`: erizo, gato o perro con sus accesorios; `PetCard`, `PetTab`: mascota elegida con fondo, acceso a la tienda e íconos de insignias; `HealthyBreaksDialog`: puntos según la duración; `GuideBreathingDialog`: sonido de fondo silenciable y 5 pts la primera del día; `RemindersScreen`: hasta 3 recordatorios; `ActivitiesTab`: respiraciones en el historial; `AppNavigation`: ruta `shop`; nombre por defecto según la mascota (Púas, Michi, Toby); insignias en tarjetas del mismo tamaño (ícono y nombre) con detalle al tocarlas (cómo se gana y fecha de obtención); el nombre de la mascota se cambia en Progreso → Mascota (ya no en Inicio); tareas del día en tarjetas con ícono y título, con el detalle, *Realizar* y *Cambiar* al tocarlas; la respiración guiada toca un sonido por fase (inhalar, sostener, exhalar) al mismo tiempo que la indicación; la imagen de los avisos es un retrato cuadrado de la mascota actual con accesorios y fondo `ProfileScreen`/`ProfileRoute`: la fila "Ajustes de la app" reemplaza al sonido, la animación y la sección de permisos; al cerrar sesión se quitan los avisos de la barra. `DailyTasksCard`: "Realizar" abre la tarea en pantalla completa y solo al acabar el tiempo se marca; `TaskNoteDialog`: "Guardar y empezar". `setup/`: Mis datos pide el sexo y ya no el sonido de los avisos; `QuestionnaireScreen`: no vuelve a pedir el sexo si ya está en Mis datos. `SettingsScreen`: sección "Avisos del límite diario". `components/FocusSessionScreen` (pantalla completa con cuenta regresiva, compartida por tareas, pausas y descanso visual); `HealthyBreaksCard` y `VisualRestDialog` la usan. `components/StreakFlame` (llama animada por nivel de racha, se apaga al perderla) y `components/StreakCalendarDialog` (calendario mensual de la racha), abierto desde `StreakCard`. `PetArt`/`AnimatedPet`/`PetCard`: ánimo preocupado. |
| `0.12.0` | `consent/` (`ConsentScreen`, `ConsentDocumentScreen`, `ConsentSync`); `splash/SplashIntro` (intro animada) | Reorganización por funcionalidad: `screens/` y `viewmodels/` se reemplazan por una carpeta por sección; `StreakViewModel` y `WeeklyChallengeViewModel` pasan a `components/`; archivos renombrados: `homeScreen.kt` → `HomeScreen.kt`, `HomeViewMode.kt` → `HomeViewModel.kt`. `RootNavigation` empieza en el consentimiento; Perfil permite ver el consentimiento y darse de baja; los textos de Monitoreo e Intervenciones dicen *Equilibria* en lugar de *MHealt*; el NMP-Q inicial indica el rango de edad (18 a 26) y marca en rojo una edad fuera de él |
| `0.11.0` | `WeeklyChallengeCard`, `WeeklyChallengeViewModel` | `homeScreen`: tarjeta del reto semanal |
| `0.10.0` | `QuestionnaireGate`, `QuestionnaireScreen`, `QuestionnaireViewModel` (NMP-Q); `ProfileViewModel`; `TaskNoteDialog` | `RootNavigation`: el NMP-Q inicial va antes de la app; `ProfileRoute`, `ProfileScreen`: datos del NMP-Q y estado de evaluaciones; `DailyTasksCard`: notas |
| `0.9.0` | `SummaryTab`, `SummaryViewModel` | `ProgressScreen`: pestaña Resumen |
| `0.8.0` | `ProgressScreen`, `ActivitiesTab`, `PetTab`, `ProgressViewModel`; `DailyTasksCard`, `PersonalTasksCard`, `PetNameDialog`, `StreakCard`, `StreakViewModel` | `homeScreen`, `HomeViewModel`, `MichiCard`: puntos, tareas y ánimo según el uso; `AppNavigation`: pestaña Progreso; `RootNavigation`: sincroniza el uso al iniciar sesión; `HealthyBreaksDialog`: puntos por pausa |
| `0.7.0` | `MonitoringComponents`, `MonitoringViewModel` | Pantallas de Monitoreo: selección de día e historial de 7 días; `ProfileScreen`: ajuste de márgenes |
| `0.6.0` | `RootNavigation`; `screens/auth/` (`AuthRoute`, `WelcomeScreen`); `screens/profile/` (`ProfileRoute`, `ProfileScreen`); `AuthViewModel`, `AuthViewModelFactory` | `AppNavigation`: pestaña Perfil y cierre de sesión; `homeScreen`, `HomeViewModel`, `MichiCard`: saludo con el nombre; `GoalsScreen`, `DailyGoalScreen`: "límite diario" |
| `0.5.0` | — | `homeScreen`, `HomeViewModel`, `MichiCard`: avances de Michi |
| `0.4.0` | `RemindersScreen`; `screens/interventions/` completo | `AppNavigation`, `GoalsScreen`: acceso a recordatorios e intervenciones |
| `0.3.0` | `GoalsScreen`, `DailyGoalScreen` | `AppNavigation`: pestaña Objetivos |
| `0.2.0` | Carpeta creada: `AppNavigation`, `homeScreen`, `HomeViewModel`, `MichiCard`, pantallas de Monitoreo | — |
