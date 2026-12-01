plugins {
    alias(libs.plugins.pocketledger.android.library)
    alias(libs.plugins.pocketledger.android.compose)
}

android {
    namespace = "dev.mayurjain.pocketledger.core.designsystem"
}

dependencies {
    api(project(":core:domain"))
}
