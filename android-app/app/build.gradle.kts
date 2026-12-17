import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")   // compilateur Compose (Kotlin 2)
}

// Numéro de version : celui de la fabrication GitHub, pour que chaque nouvelle
// version puisse s'installer par-dessus la précédente.
val numeroVersion = (System.getenv("GITHUB_RUN_NUMBER") ?: "1").toInt()

android {
    namespace = "fr.allyourtank.app"
    // Compilé avec Android 36 (celui que demande le kit graphisme). targetSdk reste 34 :
    // le monter changerait le comportement de l'appli sur les téléphones récents.
    compileSdk = 36

    defaultConfig {
        applicationId = "fr.allyourtank.app"
        minSdk = 26          // Android 8.0 et plus récent
        targetSdk = 34
        versionCode = numeroVersion
        // 1.1 décidé à la main (voir CHANGELOG.md), le dernier chiffre ajouté par la fabrication
        versionName = "1.1.$numeroVersion"
    }

    // Clé de signature : elle est gardée dans les « secrets » GitHub du dépôt
    // (ANDROID_KEYSTORE_BASE64, ANDROID_KEYSTORE_PASSWORD), jamais dans le code.
    // Le workflow la dépose dans ANDROID_KEYSTORE_FILE avant de fabriquer l'appli.
    // Toutes les versions sont signées pareil : une mise à jour s'installe
    // par-dessus l'ancienne.
    // Sans ces secrets (copie du projet, fabrication sur votre PC), l'appli est
    // signée avec la clé de test d'Android : elle s'installe, mais il faudra
    // désinstaller l'ancienne version à chaque changement de clé.
    val fichierCle = System.getenv("ANDROID_KEYSTORE_FILE")
    val motDePasseCle = System.getenv("ANDROID_KEYSTORE_PASSWORD")
    val clePresente = !fichierCle.isNullOrBlank() && !motDePasseCle.isNullOrBlank()
    signingConfigs {
        if (clePresente) {
            create("brasserie") {
                storeFile = file(fichierCle!!)
                storePassword = motDePasseCle
                keyAlias = "appli"
                keyPassword = motDePasseCle
            }
        }
    }

    buildTypes {
        release {
            // R8 : retire le code inutilisé des bibliothèques (Compose, Glance…) et
            // raccourcit les noms. L'appli est bien plus petite. Les règles des
            // bibliothèques sont fournies avec elles ; les nôtres sont dans
            // proguard-rules.pro.
            isMinifyEnabled = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName(if (clePresente) "brasserie" else "debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    // Jetpack Compose : l'interface est décrite en Kotlin au lieu de fichiers XML.
    // Le compilateur Compose vient du plugin org.jetbrains.kotlin.plugin.compose.
    buildFeatures {
        compose = true
    }
    packaging {
        resources {
            // Fichiers de licence en double dans certaines bibliothèques
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    // Le journal des changements (android-app/CHANGELOG.md) est copié dans l'appli
    // pour l'écran « Quoi de neuf » : un seul fichier à tenir à jour.
    sourceSets.getByName("main").assets.srcDir(layout.buildDirectory.dir("generated/journal"))

    lint {
        // Les vérifications du Play Store ne concernent pas une appli installée à la main
        checkReleaseBuilds = false
        abortOnError = false
    }
}

val copierJournal = tasks.register<Copy>("copierJournal") {
    from(rootProject.file("CHANGELOG.md"))
    into(layout.buildDirectory.dir("generated/journal"))
}
tasks.named("preBuild") { dependsOn(copierJournal) }

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    // Kit graphisme commun : thème, couleurs, police du nom, composants (apporte aussi kit-base).
    implementation(project(":kit-compose"))

    implementation("androidx.work:work-runtime-ktx:2.9.1")

    // Compose. La « BOM » fixe d'un coup des versions compatibles entre elles :
    // 2025.05.01 (Compose 1.8, Material 3 1.3), la même que le kit graphisme.
    val compose = platform("androidx.compose:compose-bom:2025.05.01")
    implementation(compose)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")   // icônes (Réglages…)
    implementation("androidx.compose.ui:ui-tooling-preview")
    debugImplementation("androidx.compose.ui:ui-tooling")   // aperçus (@Preview) dans Android Studio
    implementation("androidx.activity:activity-compose:1.9.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.3")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.3")   // lifecycleScope (écran du widget)
    // Tâches en arrière-plan (lecture réseau hors du fil principal)
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")

    // Le widget, écrit avec Jetpack Glance (Compose pour les widgets).
    // 1.1.0, inchangée pour l'instant.
    implementation("androidx.glance:glance-appwidget:1.1.0")
    // Mémoire de chaque widget (Glance l'utilise déjà ; nommée ici car le code s'en sert)
    implementation("androidx.datastore:datastore-preferences-core:1.0.0")

    // Tests sur l'ordinateur (src/test) : rien de tout ça n'entre dans l'appli.
    testImplementation("junit:junit:4.13.2")
    // Le org.json d'Android est vide hors du téléphone : on prend le vrai pour les tests.
    testImplementation("org.json:json:20240303")
}
