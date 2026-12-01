plugins {
    alias(libs.plugins.kotlin.jvm)
    id("io.github.ssimco.kotlinx-gettext") version "0.8.0"
}

dependencies {
    implementation(kotlin("stdlib"))
    implementation("io.github.ssimco:kotlinx-gettext-jvm:0.8.0")
}

gettext {
    potFile.set(File(projectDir, "src/messages.pot"))
    keywords.set(listOf("tr","trn:1,2"))
}