pluginManagement {
    includeBuild("build-logic")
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

rootProject.name = "PocketLedger"

include(":app")
include(":core:model")
include(":core:domain")
include(":core:database")
include(":core:data")
include(":core:designsystem")
include(":core:testing")
include(":feature:dashboard")
include(":feature:transactions")
include(":feature:budgets")
include(":feature:settings")
