plugins {
    // Même chaîne d'outils que Firefox pour Android (Kotlin intégré au plugin Android depuis AGP 9).
    id("com.android.application") version "9.5.1" apply false
    // Version de Kotlin utilisée par le plugin Android (doit correspondre au plugin Compose).
    id("org.jetbrains.kotlin.android") version "2.4.21" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.4.21" apply false
}
