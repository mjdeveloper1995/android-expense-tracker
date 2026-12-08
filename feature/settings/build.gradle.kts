plugins {
    alias(libs.plugins.pocketledger.android.feature)
}

android {
    namespace = "dev.mayurjain.pocketledger.feature.settings"
}

dependencies {
    implementation(libs.androidx.activity.compose)
}
