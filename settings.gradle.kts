pluginManagement { repositories { google(); mavenCentral(); gradlePluginPortal() } }
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories { google(); mavenCentral() }
}
rootProject.name = "MHealt"

// :shared     -> lógica compartida (Kotlin Multiplatform): modelos, reglas, casos de uso
//                y repositorios en memoria (sin base de datos).
// :app        -> app Android (usa :shared).
// :desktopApp -> app de escritorio con Compose Multiplatform (usa :shared).
include(":shared")
include(":app")
include(":desktopApp")
