plugins {
    alias(libs.plugins.pocketledger.android.library)
    alias(libs.plugins.pocketledger.hilt)
    alias(libs.plugins.room)
}

android {
    namespace = "dev.mayurjain.pocketledger.core.database"
}

room {
    schemaDirectory("$projectDir/schemas")
}

dependencies {
    api(project(":core:model"))
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.test.ext.junit)
}
