plugins {
    id("com.android.application")
    id("com.google.gms.google-services")
}

val sharedBackendOrigin = providers.gradleProperty("floodWatchBackendOrigin").orElse("").get()
require(sharedBackendOrigin.isEmpty() || Regex("https://[a-z0-9-]+\\.[a-z0-9-]+\\.workers\\.dev").matches(sharedBackendOrigin)) {
    "floodWatchBackendOrigin must be an HTTPS workers.dev origin without a path."
}

android {
    namespace = "com.um.floodwatch"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.um.floodwatch"
        minSdk = 26
        targetSdk = 35
        versionCode = 5
        versionName = "1.1.3"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    flavorDimensions += "environment"
    productFlavors {
        create("production") {
            dimension = "environment"
            buildConfigField("boolean", "IS_DEVELOPMENT_BUILD", "false")
            buildConfigField("boolean", "USE_FIREBASE_EMULATORS", "false")
            buildConfigField("String", "SHARED_REPORT_ORIGIN", "\"$sharedBackendOrigin\"")
        }
        create("development") {
            dimension = "environment"
            applicationIdSuffix = ".dev"
            buildConfigField("boolean", "IS_DEVELOPMENT_BUILD", "true")
            buildConfigField("boolean", "USE_FIREBASE_EMULATORS", "true")
            buildConfigField("String", "SHARED_REPORT_ORIGIN", "\"\"")
        }
    }
    buildFeatures { viewBinding = true; buildConfig = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

// Only the production flavor consumes the registered Firebase Android app config.
// The development flavor initializes explicit local-only FirebaseOptions in Application.
tasks.configureEach {
    if (name.startsWith("processDevelopment") && name.endsWith("GoogleServices")) {
        enabled = false
    }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test:runner:1.7.0")
    androidTestImplementation("androidx.test.ext:junit:1.3.0")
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
