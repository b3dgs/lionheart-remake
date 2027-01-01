pluginManagement {
    repositories {
        mavenCentral()
        gradlePluginPortal()
    }
}

val engine = file(providers.gradleProperty("engineDir").orElse("../../lionengine").get()).resolve("ios")
require(engine.resolve("launcher-ios").isDirectory) { "Set -PengineDir to a LionEngine main checkout" }

dependencyResolutionManagement {
    repositories {
        // LionEngine modules installed from the pinned checkout, see README.md.
        mavenLocal { mavenContent { includeGroup("com.b3dgs.lionengine") } }
        maven("https://central.sonatype.com/repository/maven-snapshots") {
            mavenContent { snapshotsOnly() }
        }
        // D8, which rewrites the classes for the class library of RoboVM.
        google { mavenContent { includeGroup("com.android.tools") } }
        mavenCentral()
    }
    // The versions of RoboVM and of D8, those of the engine.
    versionCatalogs { create("libs") { from(files(engine.resolve("gradle/libs.versions.toml"))) } }
}
rootProject.name = "lionheart-remake-ios"

// The iOS front-end of the engine: the projects of its own Gradle build, compiled from the pinned checkout.
includeBuild(engine)
