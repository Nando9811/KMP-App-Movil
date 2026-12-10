
import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")

    // Documentación del código como sitio web: ./gradlew :app:dokkaGenerate
    id("org.jetbrains.dokka")
}

// Firma de la versión de publicación (ver docs/PUBLICACION.md).
// Los datos de la llave salen de keystore.properties (en la raíz, fuera de Git)
// o de variables de entorno; si no hay, el release se compila sin firmar.
val keystoreProperties = Properties().apply {
    val file = rootProject.file("keystore.properties")
    if (file.exists()) file.inputStream().use(::load)
}

fun signingValue(key: String, env: String): String? =
    keystoreProperties.getProperty(key) ?: System.getenv(env)

val releaseStoreFile = signingValue("storeFile", "EQUILIBRIA_STORE_FILE")

android {
    namespace = "com.mhealt.app"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.mhealt.app"
        minSdk = 26
        // Google Play exige apuntar a una versión reciente de Android.
        targetSdk = 36
        // Subir versionCode en cada publicación (Play no acepta uno repetido).
        versionCode = 5
        versionName = "0.15.0"
    }

    signingConfigs {
        create("release") {
            if (releaseStoreFile != null) {
                storeFile = rootProject.file(releaseStoreFile)
                storePassword = signingValue("storePassword", "EQUILIBRIA_STORE_PASSWORD")
                keyAlias = signingValue("keyAlias", "EQUILIBRIA_KEY_ALIAS")
                keyPassword = signingValue("keyPassword", "EQUILIBRIA_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            // Sin ofuscar: Firebase y Compose funcionan igual que en depuración.
            // Si se activa, revisar proguard-rules.pro y probar el release completo.
            isMinifyEnabled = false
            isShrinkResources = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            if (releaseStoreFile != null) signingConfig = signingConfigs.getByName("release")
        }
    }

    buildFeatures {
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }


}

dependencies {
    // Lógica compartida con escritorio (modelos, reglas, casos de uso).
    implementation(project(":shared"))
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.activity:activity-compose:1.10.0")
    // Pantalla de inicio con el ícono en todas las versiones de Android (8.0 en adelante).
    implementation("androidx.core:core-splashscreen:1.0.1")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    debugImplementation("androidx.compose.ui:ui-tooling")
    // ViewModel y ciclo de vida para Jetpack Compose.
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    // Navegación entre pantallas.
    implementation("androidx.navigation:navigation-compose:2.8.5")
    // Ejecución de tareas periódicas en segundo plano.
    implementation("androidx.work:work-runtime-ktx:2.10.1")
    // Versión de prueba: sin Firebase ni inicio de sesión con Google. Los datos
    // se guardan en el celular (data/local/db/LocalFirestore).
}

// Configuración de Dokka (ver docs/GUIA_DOCUMENTACION.md).
// El sitio se genera en app/build/dokka/html/index.html.
dokka {
    moduleName.set("Equilibria")
    moduleVersion.set(android.defaultConfig.versionName ?: "sin versión")

    dokkaSourceSets.configureEach {
        // Descripción del módulo y de cada paquete en la portada del sitio.
        includes.from("Module.md")

        // Documenta también lo marcado como internal.
        documentedVisibilities.set(
            setOf(
                org.jetbrains.dokka.gradle.engine.parameters.VisibilityModifier.Public,
                org.jetbrains.dokka.gradle.engine.parameters.VisibilityModifier.Internal
            )
        )

        // Avisa en la compilación de las declaraciones públicas sin KDoc.
        reportUndocumented.set(true)

        // Enlace "ver código" de cada declaración al archivo en GitHub.
        sourceLink {
            localDirectory.set(file("src/main/java"))
            remoteUrl("https://github.com/Nando9811/KMP-App-Movil/tree/main/app/src/main/java")
            remoteLineSuffix.set("#L")
        }
    }
}
