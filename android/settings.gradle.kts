pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositories {
        // LionEngine modules installed from the pinned checkout, see README.md.
        mavenLocal { mavenContent { includeGroup("com.b3dgs.lionengine") } }
        google()
        mavenCentral()
        maven("https://central.sonatype.com/repository/maven-snapshots") {
            mavenContent { snapshotsOnly() }
        }
    }
}
rootProject.name = "lionheart-remake"
