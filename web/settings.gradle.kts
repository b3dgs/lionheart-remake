pluginManagement {
    repositories {
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositories {
        // LionEngine modules installed from the pinned checkout, see README.md.
        mavenLocal { mavenContent { includeGroup("com.b3dgs.lionengine") } }
        maven("https://central.sonatype.com/repository/maven-snapshots") {
            mavenContent { snapshotsOnly() }
        }
        mavenCentral()
    }
}
rootProject.name = "lionheart-remake-web"

// The browser front-end of the engine: the projects of its own Gradle build, compiled from the pinned checkout.
val engine = file(providers.gradleProperty("engineDir").orElse("../../lionengine").get()).resolve("web")
require(engine.resolve("launcher-web").isDirectory) { "Set -PengineDir to a LionEngine main checkout" }
includeBuild(engine)
