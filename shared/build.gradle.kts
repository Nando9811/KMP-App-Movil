plugins {
    id("org.jetbrains.kotlin.multiplatform")
}

/*
 * Módulo compartido de Equilibria (Kotlin Multiplatform).
 *
 * Por ahora tiene un solo destino, jvm(), que usan tanto Android (:app) como
 * escritorio (:desktopApp): Android puede consumir bibliotecas JVM sin el
 * plugin de Android. Por eso el código vive en jvmMain y puede seguir usando
 * java.time.
 *
 * Para agregar web más adelante: crear el destino wasmJs(), pasar java.time a
 * kotlinx-datetime y mover el código a commonMain.
 */
kotlin {
    jvmToolchain(21)
    jvm {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        }
    }

    sourceSets {
        jvmTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}
