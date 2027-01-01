/*
 * The game on iOS: the sources of game compiled ahead of time by RoboVM, with the iOS front-end of the engine (its
 * docs/features/ios-frontend.md).
 *
 * - iosCheck fails on a class or a method the class library of RoboVM lacks, on any system;
 * - iosSimulatorApp makes the application of the simulator of this Mac, on macOS with Xcode;
 * - iosPackage makes build/LionheartRemake-iOS.ipa for a device, on macOS with Xcode. It is not signed unless
 *   -Pios.identity names a signature: iOS installs a signed application only.
 *
 * The songs are the packs of the web build, since no native library of sc68 exists for iOS: run its task webSongs first
 * (./web/gradlew -p web webSongs), or give their folder with -PsongsDir.
 */
plugins {
    `java-library`
    checkstyle
}

val engine = file(providers.gradleProperty("engineDir").orElse("../../lionengine").get())
val engineVersion = "11.0.0-SNAPSHOT"
val buildtoolsVersion = "3.0.0-SNAPSHOT"
val songs = file(providers.gradleProperty("songsDir").orElse("../web/build/web-songs").get())

java {
    sourceCompatibility = JavaVersion.VERSION_21
    targetCompatibility = JavaVersion.VERSION_21
}

/** The sources of game, without Stream.toList(), which the class library of RoboVM lacks and D8 does not rewrite. */
val gameSources = tasks.register<Sync>("gameSources") {
    from("../game/src/main/java")
    val collected = ".collect(java.util.stream.Collectors.collectingAndThen(java.util.stream.Collectors.toList(), " +
        "java.util.Collections::unmodifiableList))"
    filter { it.replace(".toList()", collected) }
    filteringCharset = "UTF-8"
    into(layout.buildDirectory.dir("generated/game"))
}

sourceSets.main {
    java.srcDir(gameSources)
    // The resources come from game: processResources, below.
    resources.setSrcDirs(emptyList<String>())
}

val robovm = configurations.create("robovm")
val buildtools = configurations.create("buildtools") { isTransitive = false }

/** Unpacks RoboVM: its compiler, its class library, the bindings of iOS and its native libraries. */
val unpackRobovm = tasks.register<Sync>("unpackRobovm") {
    from({ tarTree(resources.gzip(robovm.singleFile)) }) {
        eachFile { path = path.substringAfter('/') }
        includeEmptyDirs = false
    }
    into(layout.buildDirectory.dir("robovm"))
}
val robovmHome: Provider<Directory> = layout.dir(unpackRobovm.map { it.destinationDir })
extra["robovmHome"] = robovmHome

dependencies {
    "robovm"(variantOf(libs.robovm.dist) { artifactType("tar.gz") })
    // The bindings of iOS, which the application brings.
    compileOnly(files(listOf("robovm-rt", "robovm-objc", "robovm-cocoatouch", "robovm-bro-bridge").map { name ->
        robovmHome.map { it.file("lib/$name.jar") }
    }))
    // The project of the iOS build of the engine, included by settings.gradle.kts, with those it brings.
    implementation("lionengine-ios:launcher-ios")
    // The versions of the engine modules: each is named without one.
    implementation(platform("com.b3dgs.lionengine:lionengine-bom:$engineVersion"))
    // The engine modules of game/pom.xml.
    for (module in listOf("core", "resources", "graphics", "render-api", "render-hqx", "level", "physics", "tilemap",
                          "runtime", "platform-api", "ecs", "traits", "camera", "composition", "scenery", "debug", "edit",
                          "network", "multiplayer", "dynamics", "input-api", "audio-api")) {
        implementation("com.b3dgs.lionengine:lionengine-$module")
    }
    // Decodes the packs of songs.
    implementation("com.b3dgs.lionengine:lionengine-audio-codec-ogg")
    // Named by the sources of game, never called: no native library of sc68 exists for iOS.
    implementation("com.b3dgs.lionengine:lionengine-audio-codec-sc68")
    buildtools("com.b3dgs:b3dgs-buildtools:$buildtoolsVersion")
}

tasks.withType<JavaCompile>().configureEach {
    options.release = 21
    options.encoding = "UTF-8"
}

// The resources of the game, without its development data, the packs of songs in the place of the modules of music.
tasks.processResources {
    from("../game/src/main/resources") {
        exclude("**/provenance.json", "**/playtests/**", "music/*.sa", "music/*.bin")
    }
    from(songs) {
        into("music")
    }
}

extra["iosMainClass"] = "com.b3dgs.lionheart.ios.Lionheart"
extra["iosName"] = "LionheartRemake"
extra["iosPlist"] = file("Info.plist")
apply(from = engine.resolve("ios/gradle/application.gradle.kts"))

for (application in listOf("iosSimulatorApp", "iosDeviceApp")) {
    tasks.named(application) {
        val packs = songs
        doFirst {
            require(packs.resolve("intro.sa").isFile) { "No songs in $packs: run ./web/gradlew -p web webSongs first" }
        }
    }
}

tasks.register<Zip>("iosPackage") {
    group = "build"
    description = "Packs the application of a device, on macOS with Xcode."
    from(tasks.named("iosDeviceApp")) {
        into("Payload/LionheartRemake.app")
    }
    // The build of the engine takes no icon. They are added to an unsigned application only: a signature covers every file.
    if (!providers.gradleProperty("ios.identity").isPresent) {
        from("src/main/icons") {
            include("*.png")
            into("Payload/LionheartRemake.app")
        }
    }
    archiveFileName = "LionheartRemake-iOS.ipa"
    destinationDirectory = layout.buildDirectory
    isPreserveFileTimestamps = false
    isReproducibleFileOrder = true
}

// Same rules, license header and suppressions as the Maven modules, on the sources of the iOS launcher.
checkstyle {
    toolVersion = "14.1.0"
    config = resources.text.fromArchiveEntry(buildtools, "checkstyle-checker.xml")
    configProperties = mapOf(
        "checkstyle.header.file" to resources.text.fromArchiveEntry(buildtools, "checkstyle-header.txt").asFile(),
        "checkstyle.suppressions.file" to
            resources.text.fromArchiveEntry(buildtools, "checkstyle-suppressions.xml").asFile(),
    )
}

tasks.named<Checkstyle>("checkstyleMain") {
    // Those of game are checked by its Maven module.
    setSource("src/main/java")
    classpath = files()
}

tasks.named("compileJava") { dependsOn("checkstyleMain") }
