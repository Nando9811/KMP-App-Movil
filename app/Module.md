# Module Equilibria

Documentación del código de Equilibria (proyecto MHealt), aplicación Android de bienestar digital para
la autorregulación del uso del smartphone.

La app sigue la arquitectura MVVM con tres capas: `ui` → `domain` → `data`.
Las capas `monitoring`, `notifications` y `sync` dan soporte con las APIs de
Android. La interfaz (`ui`) está organizada por funcionalidad: cada sección
tiene sus pantallas y su ViewModel en el mismo paquete. Cada carpeta del código tiene un README con el detalle de
su capa; esta documentación describe cada clase y función.

# Package com.mhealt.app

Punto de entrada de la aplicación (`MainActivity`).

# Package com.mhealt.app.data.device

Resumen diario de uso armado con las estadísticas de Android; implementa
`domain.repository.DailyUsageSource`.

# Package com.mhealt.app.data.local

Datos que se guardan solo en el celular, como las notas de las tareas.

# Package com.mhealt.app.data.local.preferences

Configuración guardada solo en el celular: límite diario, recordatorio,
intervenciones, seguimiento del descanso visual y aceptación del consentimiento.

# Package com.mhealt.app.data.local.db

Base de datos local de la versión de prueba (`LocalFirestore`, un archivo JSON en
el celular con la misma forma de uso que Cloud Firestore), sus fuentes de datos
(cada clase lee o escribe una parte del documento `users/{uid}` y sus
subcolecciones) y la cuenta de prueba (`LocalSession`).

# Package com.mhealt.app.data.repository

Implementaciones de los contratos de `domain.repository`. Conectan el dominio con
las fuentes de datos.

# Package com.mhealt.app.domain.model

Modelos del dominio: perfil, progreso diario, insignias, niveles, ánimo de la
mascota, racha, reto semanal y resultados de operaciones.

# Package com.mhealt.app.domain.model.catalog

Catálogo de actividades saludables por dificultad (fácil, media y difícil).

# Package com.mhealt.app.domain.model.consent

Texto del aceptación de términos y privacidad: resumen en tarjetas, casillas
de aceptación, documento completo y versión vigente.

# Package com.mhealt.app.domain.model.nmpq

Cuestionario de Nomofobia (NMP-Q): ítems, puntuación por dimensión, nivel
orientativo y límite diario sugerido.

# Package com.mhealt.app.domain.repository

Contratos (interfaces) que el dominio necesita para leer y guardar datos sin
depender de la base de datos ni de Android.

# Package com.mhealt.app.domain.usecase

Casos de uso: una clase por acción, con las reglas de negocio de puntos, racha,
insignias, reto semanal, NMP-Q y sincronización del uso.

# Package com.mhealt.app.monitoring.service

Cálculo del uso del celular a partir de las estadísticas de Android: tiempo de
pantalla, encendidos, uso por aplicación y por franja, y resumen diario.

# Package com.mhealt.app.monitoring.usage

Comprobación y solicitud del permiso de acceso a datos de uso.

# Package com.mhealt.app.notifications

Notificaciones y trabajos en segundo plano: avisos del límite diario,
recordatorio diario y descanso visual.

# Package com.mhealt.app.sync

Paso periódico del resumen diario de uso y la analítica a la base de datos local.

# Package com.mhealt.app.ui.auth

Bienvenida, crear la cuenta de prueba e iniciar sesión, y su ViewModel.

# Package com.mhealt.app.ui.consent

Términos y privacidad: resumen con casillas, documento completo y registro de
la aceptación en la base de datos local al iniciar sesión.

# Package com.mhealt.app.ui.components

Tarjetas y diálogos reutilizables: la mascota (erizo animado), racha, reto semanal, tareas del día,
tareas personales y notas. Incluye los ViewModels de las tarjetas de racha y
reto semanal.

# Package com.mhealt.app.ui.goals

Objetivos: límite diario y acceso a recordatorios e intervenciones.

# Package com.mhealt.app.ui.goals.reminders

Configuración del recordatorio diario.

# Package com.mhealt.app.ui.home

Pantalla de Inicio y su ViewModel.

# Package com.mhealt.app.ui.interventions

Intervenciones: pausas saludables, respiración guiada y descanso visual.

# Package com.mhealt.app.ui.monitoring

Monitoreo: tiempo de uso, encendidos de pantalla y apps por franja, y su ViewModel.

# Package com.mhealt.app.ui.navigation

Navegación raíz (consentimiento, acceso o app) y navegación principal con la barra inferior.

# Package com.mhealt.app.ui.profile

Perfil del usuario, términos aceptados y baja de la cuenta,
permisos, evaluaciones y cierre de sesión, y su ViewModel.

# Package com.mhealt.app.ui.setup

Datos iniciales tras el primer inicio de sesión (nombre, edad, qué estudia,
límite diario y sonido de los avisos) y su edición desde Perfil.

# Package com.mhealt.app.ui.splash

Intro animada al abrir la app: el erizo del ícono camina y aparece el nombre
*Equilibria*.

# Package com.mhealt.app.ui.progress

Progreso: resumen por día y semana, historial de actividades, nivel e
insignias, y sus ViewModels.

# Package com.mhealt.app.ui.questionnaire

Cuestionario NMP-Q inicial y final, límite diario sugerido y su ViewModel.
