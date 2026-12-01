plugins {
    alias(libs.plugins.pocketledger.android.library)
}

android {
    namespace = "dev.mayurjain.pocketledger.core.testing"
}

dependencies {
    api(project(":core:domain"))
    api(project(":core:data"))
    api(libs.junit)
    api(libs.kotlinx.coroutines.test)
    api(libs.turbine)
}
