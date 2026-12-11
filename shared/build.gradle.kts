plugins {
    id("org.jetbrains.kotlin.multiplatform")
}

/*
 * Módulo compartido de Equilibria (Kotlin Multiplatform).
 *
 * La lógica compartida (modelos, reglas, casos de uso y repositorios en
 * memoria) vive en commonMain. Por ahora hay un solo destino, jvm(), que usan
 * tanto Android (:app) como escritorio (:desktopApp): Android puede consumir
 * bibliotecas JVM sin el plugin de Android. Con un solo destino, commonMain se
 * compila como código JVM, así que puede seguir usando java.time.
 *
 * Para agregar web u otro destino más adelante: crear el destino (por ejemplo
 * wasmJs()) y pasar java.time a kotlinx-datetime y los demás usos de java.*
 * (UUID, System.currentTimeMillis) a equivalentes de Kotlin común.
 */
kotlin {
    jvmToolchain(21)
    jvm {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        }
    }

    sourceSets {
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}
