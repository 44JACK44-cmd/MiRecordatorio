// Mi Recordatorio · build raíz
// Versiones alineadas y compatibles entre sí:
// AGP 8.5.2 + Gradle 8.9 + Kotlin 2.0.21 + KSP 2.0.21-1.0.28 + Compose BOM 2024.12.01
plugins {
    id("com.android.application") version "8.5.2" apply false
    id("org.jetbrains.kotlin.android") version "2.0.21" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.0.21" apply false
    id("com.google.devtools.ksp") version "2.0.21-1.0.28" apply false
}
