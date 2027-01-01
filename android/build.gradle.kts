plugins {
    id("com.android.application") version "9.5.3"
    checkstyle
}

val engine = file(providers.gradleProperty("engineDir").orElse("../../lionengine").get())
val engineVersion = "11.0.0-SNAPSHOT"
val sc68Version = "3.0.0-SNAPSHOT"
val buildtoolsVersion = "3.0.0-SNAPSHOT"
val frontend = engine.resolve("android/platform-android/src/main")
// Storage of the options and saves: ApplicationStorage over the private files folder of the application.
val storage = engine.resolve("android/resources-android/src/main")
// Audio backend of the platform: AndroidAudioBackend over one AudioTrack, mixed in software by audio-mixer.
val audio = engine.resolve("android/audio-android/src/main")
// Input of the platform: AndroidInput, the touches, the keys and the gamepads of the device.
val input = engine.resolve("android/input-android/src/main")
require(frontend.resolve("java").isDirectory) { "Set -PengineDir to a LionEngine main checkout" }

android {
    namespace = "com.b3dgs.lionheart"
    compileSdk { version = release(37) { minorApiLevel = 2 } }
    defaultConfig {
        applicationId = "com.b3dgs.lionheart"
        minSdk = 26
        targetSdk = 37
        versionCode = 200
        versionName = "2.0.0-SNAPSHOT"
    }
    // The release is signed when the environment names the key: KEYSTORE_FILE, KEYSTORE_ALIAS and KEYSTORE_PASS, the
    // password of both the keystore and its key. Unsigned otherwise.
    val keystore = providers.environmentVariable("KEYSTORE_FILE").orNull
    if (!keystore.isNullOrEmpty()) {
        signingConfigs.create("release") {
            storeFile = file(keystore)
            storePassword = providers.environmentVariable("KEYSTORE_PASS").get()
            keyAlias = providers.environmentVariable("KEYSTORE_ALIAS").get()
            keyPassword = storePassword
        }
        buildTypes["release"].signingConfig = signingConfigs["release"]
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
        isCoreLibraryDesugaringEnabled = true
    }
    sourceSets["main"].apply {
        java.directories.addAll(listOf("../game/src/main/java", frontend.resolve("java").path, storage.resolve("java").path,
                              audio.resolve("java").path, input.resolve("java").path))
        res.directories.add(frontend.resolve("res").path)
        // Game data read from the class path: strings files and the other resources of the game.
        resources.directories.add("../game/src/main/resources")
    }
    // Development data of the game stays out of the APK: asset provenance and playtest scripts.
    packaging {
        resources.excludes += listOf("**/provenance.json", "**/playtests/**")
    }
}

val buildtools = configurations.create("buildtools") { isTransitive = false }

dependencies {
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.1.5")
    // The versions of the engine modules, as in the root pom.xml.
    implementation(platform("com.b3dgs.lionengine:lionengine-bom:$engineVersion"))
    // The engine modules of game/pom.xml, then those of the Android frontends.
    for (module in listOf("core", "resources", "graphics", "render-api", "render-hqx", "level", "physics", "tilemap",
                          "runtime", "platform-api", "ecs", "traits", "camera", "composition", "scenery", "debug", "edit",
                          "network", "multiplayer", "dynamics", "input-api", "audio-api", "render-opengl", "audio-mixer")) {
        implementation("com.b3dgs.lionengine:lionengine-$module")
    }
    // The music modules: the decoder of Sonic Arranger, on the AAR of sc68 with libsc68.so for each Android ABI.
    implementation("com.b3dgs.lionengine:lionengine-audio-codec-sc68") {
        exclude(group = "com.b3dgs", module = "sc68")
    }
    implementation("com.b3dgs:sc68:$sc68Version:android@aar")
    buildtools("com.b3dgs:b3dgs-buildtools:$buildtoolsVersion")
}

// Same rules, license header and suppressions as the Maven modules, on the Android launcher sources.
checkstyle {
    toolVersion = "14.1.0"
    config = resources.text.fromArchiveEntry(buildtools, "checkstyle-checker.xml")
    configProperties = mapOf(
        "checkstyle.header.file" to resources.text.fromArchiveEntry(buildtools, "checkstyle-header.txt").asFile(),
        "checkstyle.suppressions.file" to
            resources.text.fromArchiveEntry(buildtools, "checkstyle-suppressions.xml").asFile(),
    )
}

val checkstyleMain = tasks.register<Checkstyle>("checkstyleMain") {
    source("src/main/java")
    classpath = files()
}

tasks.named("preBuild") { dependsOn(checkstyleMain) }
