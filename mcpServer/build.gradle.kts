import de.christophprenissl.talkbackdeveloperutil.buildlogic.BuildNativeExecutable
import de.christophprenissl.talkbackdeveloperutil.buildlogic.SignMacExecutable

plugins {
    alias(libs.plugins.kotlinJvm)
    distribution
    jacoco
}

kotlin {
    jvmToolchain(21)
}

val buildNativeExecutable = tasks.register<BuildNativeExecutable>("buildNativeExecutable") {
    group = "build"
    description = "Compiles the MCP server to a native executable for Apple Silicon."
    classpath.from(tasks.jar, configurations.runtimeClasspath)
    mainClass = "de.christophprenissl.talkbackdeveloperutil.mcp.MainKt"
    reflectivePackages = listOf("io.modelcontextprotocol.kotlin.sdk.types")
    javaLauncher = javaToolchains.launcherFor {
        languageVersion = JavaLanguageVersion.of(25)
        vendor = JvmVendorSpec.GRAAL_VM
        nativeImageCapable = true
    }
    executable = layout.buildDirectory.file("native/unsigned/talkback-mcp")
}

val signNativeExecutable = tasks.register<SignMacExecutable>("signNativeExecutable") {
    description = "Copies the native executable and signs it when macSigningIdentity is set."
    unsignedExecutable = buildNativeExecutable.flatMap { it.executable }
    signingIdentity = providers.gradleProperty("macSigningIdentity")
    signingKeychain = providers.gradleProperty("macSigningKeychain")
    signedExecutable = layout.buildDirectory.file("native/signed/talkback-mcp")
}

distributions {
    main {
        distributionBaseName = "talkback-mcp"
        contents {
            from(rootProject.layout.projectDirectory) {
                include("LICENSE", "NOTICE", "THIRD_PARTY_NOTICES.md")
            }
            from(signNativeExecutable) {
                into("bin")
                filePermissions { unix("755") }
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
