
plugins {
    id("com.android.application") version "9.5.3" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.4.21" apply false

    // Kotlin Multiplatform (módulo :shared) y Kotlin/JVM (escritorio).
    id("org.jetbrains.kotlin.multiplatform") version "2.4.21" apply false
    id("org.jetbrains.kotlin.jvm") version "2.4.21" apply false

    // Compose Multiplatform para la app de escritorio.
    id("org.jetbrains.compose") version "1.11.0" apply false

    // Plugin para conectar la aplicación Android con Firebase.
    id("com.google.gms.google-services") version "4.4.2" apply false

    // Genera la documentación del código (KDoc) como sitio web.
    id("org.jetbrains.dokka") version "2.3.0" apply false
}
