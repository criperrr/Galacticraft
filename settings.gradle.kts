pluginManagement {
    repositories {
        mavenLocal {
            content {
                includeGroup("dev.galacticraft")
                includeGroup("dev.galacticraft.mojarn")
            }
        }
        maven("https://maven.fabricmc.net/") {
            name = "Fabric"
            content {
                includeGroup("net.fabricmc")
                includeGroup("net.fabricmc.fabric-api")
                includeGroup("net.fabricmc.unpick")
                includeGroup("fabric-loom")
            }
        }
        maven(url = rootDir.resolve("gradle/local-maven")) {
            name = "LocalGalacticraftMirror"
            content {
                includeGroup("dev.galacticraft")
                includeGroup("dev.galacticraft.mojarn")
            }
        }
        maven("http://5.161.199.182/repository/maven-releases/") {
            isAllowInsecureProtocol = true
            // https://maven.galacticraft.net/repository/maven-releases
            content {
                includeGroup("dev.galacticraft")
                includeGroup("dev.galacticraft.mojarn")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

rootProject.name = "Galacticraft"

// First-party addons (each applying fabric-loom and depending on root via namedElements)
// are included here as they enter development (e.g. ":addons:colonization" in PLAN_16 A1).