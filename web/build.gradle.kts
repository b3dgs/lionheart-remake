/*
 * The game in a web page: the sources of game compiled with TeaVM to WebAssembly and to JavaScript, with the browser
 * front-end of the engine (its docs/features/web-frontend.md).
 *
 * The task webPage writes the page in build/web, a folder any static server gives:
 * - index.html and loader.js, the page of the engine;
 * - game.wasm with its runtime, and game.js, the same game for a browser without the garbage collection of WebAssembly;
 * - assets, with their index files.txt: game.zip, the resources of the game but its modules of music, and the pack of
 *   songs of each module, played by the decoder of the desktop and encoded by the program ffmpeg (SongPacker).
 */
import org.teavm.gradle.api.OptimizationLevel

plugins {
    java
    checkstyle
    id("org.teavm") version "0.17.1"
}

val engineWeb = file(providers.gradleProperty("engineDir").orElse("../../lionengine").get()).resolve("web")
val engineVersion = "11.0.0-SNAPSHOT"
val sc68Version = "3.0.0-SNAPSHOT"
val buildtoolsVersion = "3.0.0-SNAPSHOT"

java {
    sourceCompatibility = JavaVersion.VERSION_21
    targetCompatibility = JavaVersion.VERSION_21
}

sourceSets.main {
    java.srcDir("../game/src/main/java")
}

/** The tools of this build, run on the desktop with the game. */
val tools = sourceSets.create("tools") {
    compileClasspath += sourceSets.main.get().output
    runtimeClasspath += sourceSets.main.get().output
}
configurations[tools.implementationConfigurationName].extendsFrom(configurations.implementation.get())

val buildtools = configurations.create("buildtools") { isTransitive = false }

dependencies {
    // The projects of the web build of the engine, included by settings.gradle.kts.
    for (module in listOf("launcher-web", "platform-web", "resources-web", "classlib-web")) {
        implementation("lionengine-web:$module")
    }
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
    // Named by the sources of game, not in the page: a browser runs no native library.
    implementation("com.b3dgs.lionengine:lionengine-audio-codec-sc68")
    // Its natives play the songs for SongPacker, on the systems of the desktop game.
    for (system in listOf("linux", "linux-arm64", "macos", "windows")) {
        "toolsRuntimeOnly"("com.b3dgs:sc68:$sc68Version:natives-$system")
    }
    testImplementation(platform("org.junit:junit-bom:6.1.3"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    buildtools("com.b3dgs:b3dgs-buildtools:$buildtoolsVersion")
}

tasks.withType<JavaCompile>().configureEach {
    options.release = 21
    options.encoding = "UTF-8"
}

teavm {
    all {
        mainClass = "com.b3dgs.lionheart.web.Web"
        // The loop waits for the frames of the display, and a file for the server.
        asyncEnabled = true
        optimization = OptimizationLevel.AGGRESSIVE
        outOfProcess = false
    }
    js {
        targetFileName = "game.js"
        obfuscated = true
    }
    wasmGC {
        targetFileName = "game.wasm"
        obfuscated = true
        copyRuntime = true
        // The memory of the direct buffers, in megabytes, whole from the start: TeaVM does not see that a browser, that
        // of a phone for example, refuses to extend it, and the game stops there.
        minDirectBuffersSize = 64
        maxDirectBuffersSize = 64
    }
}

val gameResources = file("../game/src/main/resources")

/** The songs of the modules of music, played once each. */
val webSongs = tasks.register<JavaExec>("webSongs") {
    description = "Plays the modules of music and writes their packs of songs."
    val modules = gameResources.resolve("music")
    val packs = layout.buildDirectory.dir("web-songs")
    classpath = tools.runtimeClasspath + files(gameResources)
    mainClass = "com.b3dgs.lionheart.web.tools.SongPacker"
    args(modules.path, packs.get().asFile.path)
    inputs.dir(modules).withPathSensitivity(PathSensitivity.RELATIVE)
    outputs.dir(packs)
}

/** The resources of the game in one file, without its development data nor its modules of music. */
val webArchive = tasks.register<Zip>("webArchive") {
    description = "Packs the resources of the game."
    from(gameResources)
    exclude("**/provenance.json", "**/playtests/**", "music/*.sa", "music/*.bin")
    archiveFileName = "game.zip"
    destinationDirectory = layout.buildDirectory.dir("web-archive")
    isPreserveFileTimestamps = false
    isReproducibleFileOrder = true
}

/** The files of the game beside the page, listed for it: a browser cannot list a folder. */
val webAssets = tasks.register<Sync>("webAssets") {
    description = "Gathers the files of the game and lists them."
    from(webArchive)
    from(webSongs) {
        into("music")
    }
    into(layout.buildDirectory.dir("web-assets"))
    doLast {
        val files = destinationDir.walkTopDown().filter { it.isFile }.map { it.relativeTo(destinationDir) }
        val paths = files.map { it.invariantSeparatorsPath }.sorted()
        destinationDir.resolve("files.txt").writeText(paths.joinToString("") { it + "\n" })
    }
}

tasks.register<Sync>("webPage") {
    group = "build"
    description = "Writes the page of the game in build/web."
    from(engineWeb.resolve("gradle/page")) {
        filesMatching("index.html") {
            filter { it.replace("@title@", "Lionheart Remake") }
        }
    }
    from(tasks.named("generateJavaScript"))
    from(tasks.named("generateWasmGC"))
    // Written in the folder of the task before.
    dependsOn("copyWasmGCRuntime")
    from(webAssets) {
        into("assets")
    }
    into(layout.buildDirectory.dir("web"))
    includeEmptyDirs = false
}

// Same rules, license header and suppressions as the Maven modules, on the sources of the web launcher.
checkstyle {
    toolVersion = "14.1.0"
    config = resources.text.fromArchiveEntry(buildtools, "checkstyle-checker.xml")
    configProperties = mapOf(
        "checkstyle.header.file" to resources.text.fromArchiveEntry(buildtools, "checkstyle-header.txt").asFile(),
        "checkstyle.suppressions.file" to
            resources.text.fromArchiveEntry(buildtools, "checkstyle-suppressions.xml").asFile(),
    )
}

tasks.withType<Checkstyle>().configureEach {
    classpath = files()
}

// The tests have other rules, those of the Maven modules only.
tasks.named("checkstyleTest") { enabled = false }

tasks.named<Checkstyle>("checkstyleMain") {
    // Those of game are checked by its Maven module.
    setSource("src/main/java")
}

tasks.named("compileJava") { dependsOn("checkstyleMain", "checkstyleTools") }

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
}
