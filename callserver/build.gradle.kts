plugins { id("com.android.application") }

android {
    namespace = "com.sentongoharuna.callserver"
    compileSdk = 36
    defaultConfig {
        applicationId = "com.sentongoharuna.callserver"
        minSdk = 26
        targetSdk = 36
        versionCode = 3
        versionName = "1.2-text-ack"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation("org.java-websocket:Java-WebSocket:1.6.0")
}
