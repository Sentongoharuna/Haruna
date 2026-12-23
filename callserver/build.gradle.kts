plugins { id("com.android.application") }

android {
    sourceSets.getByName("main").java.srcDir("../callcommon")
    namespace = "com.sentongoharuna.callserver"
    compileSdk = 36
    defaultConfig {
        applicationId = "com.sentongoharuna.callserver52"
        minSdk = 26
        targetSdk = 36
        versionCode = 16
        versionName = "5.2-independent"
        testInstrumentationRunner = "com.sentongoharuna.callserver.Proof77"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation("com.google.zxing:core:3.5.3")
    implementation("com.squareup.okhttp3:okhttp-tls:4.12.0")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
    implementation("org.java-websocket:Java-WebSocket:1.6.0")
}
