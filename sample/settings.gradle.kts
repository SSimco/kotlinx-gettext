// The sample is a separate build.
// By default, it uses the kotlinx-gettext sources in the parent directory,
// so it always reflects local changes.
// Pass -PuseMavenLocal=true to use artifacts published to Maven Local instead,
// which also checks the published POMs and the Gradle plugin marker.

pluginManagement {
    val useMavenLocal = providers.gradleProperty("useMavenLocal").orNull.toBoolean()
    if (!useMavenLocal) {
        includeBuild("..")
    }
    repositories {
        if (useMavenLocal) {
            mavenLocal()
        }
        gradlePluginPortal()
        mavenCentral()
    }
}

val useMavenLocal = providers.gradleProperty("useMavenLocal").orNull.toBoolean()

// The published version, read from the parent build.
val kotlinxGettextVersion = java.util.Properties().run {
    file("../gradle.properties").inputStream().use { load(it) }
    getProperty("version")
}

dependencyResolutionManagement {
    repositories {
        if (useMavenLocal) {
            mavenLocal()
        }
        mavenCentral()
    }
    versionCatalogs {
        create("libs") {
            from(files("../gradle/libs.versions.toml"))
            version("kotlinx-gettext", kotlinxGettextVersion)
            library("kotlinx-gettext", "io.github.ssimco", "kotlinx-gettext").versionRef("kotlinx-gettext")
            plugin("kotlinx-gettext", "io.github.ssimco.kotlinx-gettext").versionRef("kotlinx-gettext")
        }
    }
}

rootProject.name = "kotlinx-gettext-sample"

if (!useMavenLocal) {
    includeBuild("..") {
        dependencySubstitution {
            // The Gradle plugin requests the compiler plugin by its Maven coordinates.
            substitute(module("io.github.ssimco:kotlinx-gettext-plugin"))
                .using(project(":kotlinx-gettext-plugin"))
            substitute(module("io.github.ssimco:kotlinx-gettext"))
                .using(project(":kotlinx-gettext"))
        }
    }
}
