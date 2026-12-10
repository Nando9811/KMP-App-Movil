import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    id("org.jetbrains.kotlin.jvm")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.compose")
}

kotlin {
    jvmToolchain(21)
}

dependencies {
    implementation(project(":shared"))
    implementation(compose.desktop.currentOs)
    implementation(compose.material3)
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-swing:1.10.2")
}

compose.desktop {
    application {
        mainClass = "com.mhealt.desktop.MainKt"
        nativeDistributions {
            targetFormats(TargetFormat.Msi, TargetFormat.Exe, TargetFormat.Dmg, TargetFormat.Deb)
            packageName = "Equilibria"
            packageVersion = "1.0.0"
            // Sin tildes: el instalador .msi de Windows no las muestra bien.
            description = "Equilibria - bienestar digital"
            vendor = "Equilibria"

            // Instaladores de Windows (.msi y .exe). Solo se generan en Windows:
            // ver .github/workflows/windows.yml.
            windows {
                iconFile.set(project.file("icons/equilibria.ico"))
                menuGroup = "Equilibria"
                shortcut = true
                dirChooser = true
                perUserInstall = true
                // Fijo para que una versión nueva reemplace a la anterior al instalar.
                upgradeUuid = "6f1d2c3a-8b7e-4f0a-9c55-2e7b1a4d9e31"
            }
        }
    }
}
