plugins {
    id("com.android.application")
}

android {
    namespace = "com.gluna05.stopalarm"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.gluna05.stopalarm"
        minSdk = 29
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation("org.osmdroid:osmdroid-android:6.1.20")
    testImplementation("junit:junit:4.13.2")
}
