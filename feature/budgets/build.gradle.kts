plugins {
    alias(libs.plugins.pocketledger.android.feature)
}

android {
    namespace = "dev.mayurjain.pocketledger.feature.budgets"
}

dependencies {
    testImplementation(project(":core:database"))
}
