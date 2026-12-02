plugins {
    id("com.android.application")
}

android {
    namespace = "id.siaga.nusantara"
    compileSdk = 35

    defaultConfig {
        applicationId = "id.siaga.nusantara"
        minSdk = 26
        targetSdk = 35
        versionCode = 2
        versionName = "1.1"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation("androidx.work:work-runtime:2.9.1")
}
