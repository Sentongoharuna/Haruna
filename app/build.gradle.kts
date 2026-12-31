import java.io.IOException
import java.net.URI
import java.security.MessageDigest

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

val stageNineBuild = providers.gradleProperty("duStage9").orNull == "true"
val fieldStudio19Build = providers.gradleProperty("duFieldStudio19").orNull == "true"
val focus16Build = providers.gradleProperty("duFocus16").orNull == "true"
val island15Build = providers.gradleProperty("duIsland15").orNull == "true"
val widgets14Build = providers.gradleProperty("duWidgets14").orNull == "true"
val control13Build = providers.gradleProperty("duControl13").orNull == "true"
val console12Build = providers.gradleProperty("duConsole12").orNull == "true"

android {
    sourceSets.getByName("main").java.srcDir("../callcommon")
    namespace = "com.sentongoharuna.pulse"
    compileSdk = 36
    buildFeatures { buildConfig = true }
    ndkVersion = "28.2.13676358"
    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            version = "3.22.1"
        }
    }

    defaultConfig {
        applicationId = "com.sentongoharuna.pulse"
        manifestPlaceholders["duLauncherName"] = "develop.uganda"
        minSdk = 24
        // Build a compact arm64 APK for the Fold and keep an equivalent x86_64 build for the emulator.
        providers.gradleProperty("duAbi40").orNull?.let { selected ->
            require(selected in setOf("arm64-v8a", "x86_64"))
            ndk { abiFilters.add(selected) }
        }
        externalNativeBuild { cmake { arguments += "-DANDROID_STL=c++_static" } }
        targetSdk = 36
        versionCode = 30025
        versionName = "300.25-main109.1"
        testInstrumentationRunner = "com.sentongoharuna.pulse.DevelopUgandaFiveModeInstrumentation"
    }

    buildTypes {
        debug {
            // Keep the test APK, its private files and its FileProvider separate from the user's camera.
            if (fieldStudio19Build) {
                applicationIdSuffix = ".camera90"
                manifestPlaceholders["duLauncherName"] = "DU Camera 109.1"
            } else if (focus16Build) {
                applicationIdSuffix = ".focus16"
                manifestPlaceholders["duLauncherName"] = "DU Focus 16"
            } else if (island15Build) {
                applicationIdSuffix = ".island15"
                manifestPlaceholders["duLauncherName"] = "DU Island 15"
            } else if (widgets14Build) {
                applicationIdSuffix = ".widgets14"
                manifestPlaceholders["duLauncherName"] = "DU Widgets 14"
            } else if (control13Build) {
                applicationIdSuffix = ".control13"
                manifestPlaceholders["duLauncherName"] = "DU Control 13"
            } else if (console12Build) {
                applicationIdSuffix = ".console12"
                manifestPlaceholders["duLauncherName"] = "DU Console 12"
            } else if (stageNineBuild) {
                applicationIdSuffix = ".stage9"
                manifestPlaceholders["duLauncherName"] = "DU Graphite 9"
            }
        }
        release {
            isMinifyEnabled = false
        }
    }

    packaging.resources.excludes += setOf("META-INF/versions/9/OSGI-INF/MANIFEST.MF", "META-INF/*.SF", "META-INF/*.RSA", "META-INF/*.DSA")
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    implementation("com.tom-roush:pdfbox-android:2.0.27.0") { isTransitive = false } // Use the existing BC 1.79 dependencies
    implementation("org.bouncycastle:bcpkix-jdk18on:1.79")
    // Official WireGuard Android userspace backend. AndroidX is supplied by DU.
    implementation("com.wireguard.android:tunnel:1.0.20260102@aar")
    implementation("com.google.firebase:firebase-messaging:24.1.1")
    implementation("com.googlecode.libphonenumber:libphonenumber:9.0.20")
    implementation("com.google.zxing:core:3.5.3")
    implementation("com.google.android.gms:play-services-code-scanner:16.1.0")
    implementation("com.alphacephei:vosk-android:0.3.75@aar")
    testImplementation("org.json:json:20240303")
    testImplementation("junit:junit:4.13.2")
    implementation("androidx.work:work-runtime:2.10.1")
    constraints {
        implementation("com.google.flogger:flogger:0.8")
        implementation("com.google.flogger:flogger-system-backend:0.8")
        implementation("com.google.protobuf:protobuf-javalite:4.29.3")
    }
    implementation("com.arthenica:smart-exception-java:0.2.1")
    implementation("dev.ffmpegkit-maintained:ffmpeg-kit-min:8.1.7")
    implementation(files("libs/contentauth.aar"))
    implementation("net.java.dev.jna:jna:5.17.0@aar")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.9.0")
    val camerax = "1.7.0"
    implementation("androidx.appcompat:appcompat:1.8.0")
    implementation("androidx.core:core-ktx:1.17.0")
    implementation("androidx.activity:activity-ktx:1.11.0")
    implementation("androidx.heifwriter:heifwriter:1.1.0")
    implementation("androidx.media3:media3-common:1.11.0")
    implementation("androidx.media3:media3-exoplayer:1.11.0")
    implementation("androidx.media3:media3-ui:1.11.0")
    implementation("androidx.media3:media3-transformer:1.11.0")
    implementation("androidx.media3:media3-inspector-frame:1.11.0")
    implementation("androidx.media3:media3-effect:1.11.0")
    implementation("androidx.camera:camera-core:$camerax")
    implementation("androidx.camera:camera-camera2:$camerax")
    implementation("androidx.camera:camera-lifecycle:$camerax")
    implementation("androidx.camera:camera-video:$camerax")
    implementation("androidx.camera:camera-view:$camerax")
    implementation("androidx.camera:camera-effects:$camerax")
    implementation("androidx.camera:camera-extensions:$camerax")
    implementation("com.google.android.gms:play-services-location:21.4.0")
    implementation("com.google.mlkit:translate:17.0.3")
    implementation("com.google.mlkit:language-id:17.0.6")
    implementation("com.google.mlkit:genai-prompt:1.0.0")
    implementation("com.google.mlkit:image-labeling:17.0.9")
    implementation("androidx.exifinterface:exifinterface:1.4.2")
    implementation("com.google.mlkit:segmentation-selfie:16.0.0-beta6")
    implementation("com.microsoft.onnxruntime:onnxruntime-android:1.23.2")
    implementation("com.google.mlkit:face-detection:16.1.7")
    implementation("com.google.mlkit:object-detection:17.0.2")
    implementation("com.google.mlkit:barcode-scanning:17.3.0")
    implementation("com.google.mlkit:text-recognition:16.0.1")
    for (script in listOf("chinese","devanagari","japanese","korean")) {
        implementation("com.google.android.gms:play-services-mlkit-text-recognition-$script:16.0.1")
    }
    implementation("com.google.mediapipe:tasks-vision:0.10.35")
    // RootEncoder owns the LIVE-only RTMPS encoder and muxer. CameraX remains
    // untouched for the other four modes and for their guarded capture path.
    implementation(files("libs/rootencoder-library-2.8.1.aar"))
    implementation(files("libs/rootencoder-encoder-2.8.1.aar"))
    implementation(files("libs/rootencoder-rtmp-2.8.1.aar"))
    implementation(files("libs/rootencoder-common-2.8.1.aar"))
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("org.java-websocket:Java-WebSocket:1.6.0")
    implementation("io.github.webrtc-sdk:android:150.7871.10")
    implementation("androidx.core:core-telecom:1.0.0")
    // Stable Jetpack WindowManager: real fold/hinge/posture information and
    // current app-window metrics. This is presentation-only; capture remains
    // owned by the existing CameraX and RootEncoder paths.
    implementation("androidx.window:window:1.5.1")
    // Keep the instrumented-test graph on modern AndroidX artifacts instead
    // of the obsolete transitive 1.0/1.1 variants requested by old metadata.
    androidTestImplementation("androidx.collection:collection:1.4.2")
    androidTestImplementation("androidx.exifinterface:exifinterface:1.4.2")
    androidTestImplementation("androidx.arch.core:core-runtime:2.2.0")
}

fun prepareTrackerAsset(destination: File, temporary: File, url: String, checksum: String) {
    destination.parentFile.mkdirs()
    val cached = System.getenv("DU_MODEL_CACHE")?.let { File(it, destination.name) }
    if (cached != null && cached.isFile) cached.copyTo(temporary, overwrite = true)
    else for (attempt in 0..3) {
        try {
            val connection = URI(url).toURL().openConnection()
            connection.connectTimeout = 15_000
            connection.readTimeout = 30_000
            connection.getInputStream().use { source -> temporary.outputStream().use { source.copyTo(it) } }
            break
        } catch (failure: IOException) {
            if (attempt == 3) throw failure
            Thread.sleep(2000L shl attempt)
        }
    }
    val digest = MessageDigest.getInstance("SHA-256")
        .digest(temporary.readBytes()).joinToString("") { "%02x".format(it) }
    check(digest == checksum) { "Checksum mismatch for ${destination.name}" }
    temporary.copyTo(destination, overwrite = true)
}

val participantAssets = layout.buildDirectory.dir("generated/participant/assets")
val prepareParticipantModel by tasks.registering {
    val destination = participantAssets.map { it.file("participant-sface.onnx") }
    outputs.file(destination)
    doLast {
        prepareTrackerAsset(destination.get().asFile, temporaryDir.resolve("sface.onnx"),
            "https://media.githubusercontent.com/media/opencv/opencv_zoo/48b10fa505aeb51fbd127fc60a5c660040e823b7/models/face_recognition_sface/face_recognition_sface_2021dec_int8.onnx",
            "2b0e941e6f16cc048c20aee0c8e31f569118f65d702914540f7bfdc14048d78a")
    }
}
android.sourceSets.getByName("main").assets.srcDir(participantAssets)
tasks.named("preBuild") { dependsOn(prepareParticipantModel) }

val typedTrackerAssets = layout.buildDirectory.dir("generated/typed-tracker/assets")
val prepareTypedTracker by tasks.registering {
    val model = typedTrackerAssets.map { it.file("efficientdet_lite0.tflite") }
    outputs.file(model)
    doLast {
        prepareTrackerAsset(
            model.get().asFile, temporaryDir.resolve("model.tflite"),
            "https://storage.googleapis.com/mediapipe-models/object_detector/efficientdet_lite0/int8/1/efficientdet_lite0.tflite",
            "0720bf247bd76e6594ea28fa9c6f7c5242be774818997dbbeffc4da460c723bb",
        )
    }
}

val typedTrackerTestAssets = layout.buildDirectory.dir("generated/typed-tracker/test-assets")
val prepareTypedTrackerTest by tasks.registering {
    val photo = typedTrackerTestAssets.map { it.file("tracker-bus.jpg") }
    val poseTest = typedTrackerTestAssets.map { it.file("hands117.jpg") }
    outputs.files(photo, poseTest)
    doLast {
        prepareTrackerAsset(
            poseTest.get().asFile, temporaryDir.resolve("hands117.jpg"),
            "https://storage.googleapis.com/mediapipe-assets/woman_hands.jpg",
            "70cbeb38e198c9862202e0979c21a99b40ca980d3e7b250176c85b1636a40f12",
        )
        prepareTrackerAsset(
            photo.get().asFile, temporaryDir.resolve("bus.jpg"),
            "https://raw.githubusercontent.com/ultralytics/assets/main/im/bus.jpg",
            "c02019c4979c191eb739ddd944445ef408dad5679acab6fd520ef9d434bfbc63",
        )
    }
}
android.sourceSets.getByName("main").assets.srcDir(typedTrackerAssets)
android.sourceSets.getByName("androidTest").assets.srcDir(typedTrackerTestAssets)
tasks.named("preBuild") { dependsOn(prepareTypedTracker) }
tasks.matching { it.name.startsWith("merge") && it.name.endsWith("AndroidTestAssets") }.configureEach {
    dependsOn(prepareTypedTrackerTest)
}

// Versioned CPU models packaged for offline Interview Cam. Verify the bytes before bundling.
val interviewAssets = layout.buildDirectory.dir("generated/interview27/assets")
val prepareInterviewModels by tasks.registering {
    val assets = listOf(
        Triple("face", "face_landmarker/face_landmarker", "64184e229b263107bc2b804c6625db1341ff2bb731874b0bcc2fe6544e0bc9ff"),
        Triple("hand", "hand_landmarker/hand_landmarker", "fbc2a30080c3c557093b5ddfc334698132eb341044ccee322ccf8bcf3607cde1"),
        Triple("pose", "pose_landmarker/pose_landmarker_lite", "59929e1d1ee95287735ddd833b19cf4ac46d29bc7afddbbf6753c459690d574a")
    )
    outputs.dir(interviewAssets)
    inputs.property("checksums", assets.joinToString())
    doLast {
        for ((name, path, sha) in assets) {
            val file = path.substringAfter('/') + ".task"
            prepareTrackerAsset(interviewAssets.get().file("interview-$name.task").asFile,
                temporaryDir.resolve(file), "https://storage.googleapis.com/mediapipe-models/$path/float16/1/$file", sha)
        }
    }
}
android.sourceSets.getByName("main").assets.srcDir(interviewAssets)
tasks.named("preBuild") { dependsOn(prepareInterviewModels) }

// On-device Interview transcription. The model archive is unchanged and pinned.
val speechAssets123 = layout.buildDirectory.dir("generated/interview123/assets")
val prepareInterviewSpeech by tasks.registering {
    val english = speechAssets123.map { it.file("interview-en123.zip") }
    val sha = "30f26242c4eb449f948e42cb302dd7a686cb29a3423a8367f99ff41780942498"
    inputs.property("englishSha256",sha)
    val speaker = speechAssets123.map { it.file("interview-speaker124.zip") }
    val speakerSha = "a74d8f51144484813e16af689bb0f916b7a111e2347f467c4933c1166097b5a7"
    inputs.property("speakerSha256",speakerSha)
    outputs.file(speaker)
    outputs.file(english)
    doLast {
        prepareTrackerAsset(speaker.get().asFile, temporaryDir.resolve("speaker.zip"),
            "https://alphacephei.com/vosk/models/vosk-model-spk-0.4.zip",speakerSha)
        prepareTrackerAsset(english.get().asFile, temporaryDir.resolve("model.zip"),
            "https://alphacephei.com/vosk/models/vosk-model-small-en-us-0.15.zip",sha)
    }
}
android.sourceSets.getByName("main").assets.srcDir(speechAssets123)
tasks.named("preBuild") { dependsOn(prepareInterviewSpeech) }
