plugins {
    alias(libs.plugins.kotlinJvm)
    application
}

kotlin {
    jvmToolchain(21)
}

dependencies {
    implementation(project(":core"))
    implementation(platform(libs.ktor.bom))
    implementation(platform(libs.koin.bom))
    implementation(libs.koin.core)
    implementation(libs.mcp.kotlinServer)
    implementation(libs.kotlinx.coroutinesCore)
    implementation(libs.kotlinx.serializationJson)
    runtimeOnly(libs.slf4j.simple)
}

application {
    mainClass = "de.christophprenissl.talkbackdeveloperutil.mcp.MainKt"
    applicationName = "talkback-mcp"
}
