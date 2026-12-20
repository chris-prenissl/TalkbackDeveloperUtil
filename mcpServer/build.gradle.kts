plugins {
    alias(libs.plugins.kotlinJvm)
    application
    jacoco
}

kotlin {
    jvmToolchain(21)
}

application {
    mainClass = "de.christophprenissl.talkbackdeveloperutil.mcp.MainKt"
    applicationName = "talkback-mcp"
}

distributions {
    main {
        contents {
            from(rootProject.layout.projectDirectory) {
                include("LICENSE", "NOTICE", "THIRD_PARTY_NOTICES.md")
            }
        }
    }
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
