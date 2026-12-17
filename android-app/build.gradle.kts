// Versions des outils de fabrication, communes à toute l'appli (et au kit graphisme,
// qui utilise les plugins déclarés ici).
//  - Android Gradle Plugin 8.13.2 : la dernière version 8 ; elle demande Gradle 8.13 ou plus
//    (le wrapper fixe Gradle 8.14.3, voir gradle/wrapper/gradle-wrapper.properties).
//  - Kotlin 2.3.21 : depuis Kotlin 2, le compilateur Compose est fourni par le plugin
//    org.jetbrains.kotlin.plugin.compose, toujours à la même version que Kotlin.
plugins {
    id("com.android.application") version "8.13.2" apply false
    id("org.jetbrains.kotlin.android") version "2.3.21" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.3.21" apply false
}
