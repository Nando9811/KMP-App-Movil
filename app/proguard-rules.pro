# Reglas de R8 para Equilibria.
# Hoy el release se compila sin ofuscar (isMinifyEnabled = false en app/build.gradle.kts).
# Si se activa, estas reglas mantienen lo que se usa por reflexión:

# Trabajos de WorkManager (se crean por su nombre de clase).
-keep class * extends androidx.work.ListenableWorker { <init>(...); }

# Modelos que Firestore pudiera leer o escribir por reflexión.
-keep class com.mhealt.app.domain.model.** { *; }

# Credential Manager / Google ID.
-keep class com.google.android.libraries.identity.googleid.** { *; }
-if class androidx.credentials.CredentialManager
-keep class androidx.credentials.playservices.** { *; }
