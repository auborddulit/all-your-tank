pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "all-your-tank-app"
include(":app")

// Kit graphisme commun (sous-module Git kit-graphisme-app/, à la racine du dépôt).
// kit-base : couleurs, police, textes ; kit-compose : thème et composants des écrans.
include(":kit-base")
project(":kit-base").projectDir = file("../kit-graphisme-app/kit-base")
include(":kit-compose")
project(":kit-compose").projectDir = file("../kit-graphisme-app/kit-compose")
