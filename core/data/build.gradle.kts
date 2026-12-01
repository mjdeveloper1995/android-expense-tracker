plugins {
    alias(libs.plugins.pocketledger.android.library)
    alias(libs.plugins.pocketledger.hilt)
}

android {
    namespace = "dev.mayurjain.pocketledger.core.data"
}

dependencies {
    api(project(":core:domain"))
    implementation(project(":core:database"))
    implementation(libs.androidx.room.ktx)
    implementation(libs.androidx.datastore.preferences)

    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.test.ext.junit)
    testImplementation(libs.androidx.room.runtime)
}
