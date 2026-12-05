plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlinx.gettext)
    application
}

dependencies {
    implementation(libs.kotlinx.gettext)
}

application {
    mainClass.set("MainKt")
}

gettext {
    potFile.set(File(projectDir, "src/messages.pot"))
    keywords.set(listOf("tr","trn:1,2"))
}
