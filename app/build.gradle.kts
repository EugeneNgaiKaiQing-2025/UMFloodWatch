plugins {
    id("com.android.application")
    id("com.google.gms.google-services")
}

android {
    namespace = "com.um.floodwatch"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.um.floodwatch"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "0.1"
    }
    buildFeatures { viewBinding = true; buildConfig = true }
    buildTypes {
        getByName("debug") {
            val localEmulators = providers.gradleProperty("localFirebaseEmulators").orNull == "true"
            buildConfigField("boolean", "USE_FIREBASE_EMULATORS", localEmulators.toString())
        }
        getByName("release") {
            buildConfigField("boolean", "USE_FIREBASE_EMULATORS", "false")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
dependencies {
    testImplementation("junit:junit:4.13.2")
    implementation(platform("com.google.firebase:firebase-bom:34.7.0"))
    implementation("com.google.firebase:firebase-auth")
    implementation("com.google.firebase:firebase-firestore")
    implementation("org.maplibre.gl:android-sdk-opengl:13.8.1")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("androidx.fragment:fragment:1.6.2")
    implementation("androidx.core:core:1.13.0")
    implementation("androidx.recyclerview:recyclerview:1.3.2")
    implementation("androidx.exifinterface:exifinterface:1.3.7")
    implementation("androidx.lifecycle:lifecycle-livedata:2.8.7")
    implementation("com.google.android.material:material:1.12.0")
}
