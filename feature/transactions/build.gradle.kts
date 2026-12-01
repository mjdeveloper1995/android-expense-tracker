plugins {
    alias(libs.plugins.pocketledger.android.feature)
}

android {
    namespace = "dev.mayurjain.pocketledger.feature.transactions"
}

dependencies {
    testImplementation(project(":core:database"))
}
