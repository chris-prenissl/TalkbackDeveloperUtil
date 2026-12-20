import de.christophprenissl.talkbackdeveloperutil.buildlogic.BuildDeveloperTalkbackApk
import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import java.util.Properties

plugins {
    alias(libs.plugins.kotlinJvm)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    jacoco
}

val appName = "Talkback Developer Util"
val bundleId = "de.christophprenissl.talkbackdeveloperutil"
val macSigningIdentity = providers.gradleProperty("macSigningIdentity")
val iconsDirectory = layout.projectDirectory.dir("icons")

val sdkPath = providers.environmentVariable("ANDROID_HOME")
    .orElse(providers.environmentVariable("ANDROID_SDK_ROOT"))
    .orElse(
        providers.fileContents(rootProject.layout.projectDirectory.file("local.properties")).asText.map { text ->
            Properties().apply { load(text.reader()) }.getProperty("sdk.dir").orEmpty()
        },
    )
    .orElse("${System.getProperty("user.home")}/Library/Android/sdk")

compose.desktop {
    application {
        mainClass = "de.christophprenissl.talkbackdeveloperutil.MainKt"
        jvmArgs("--enable-native-access=ALL-UNNAMED")

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = appName
            packageVersion = providers.gradleProperty("appVersion").getOrElse("1.0.0")
            modules("java.prefs", "jdk.unsupported")

            windows {
                iconFile.set(iconsDirectory.file("icon.ico"))
            }
            linux {
                iconFile.set(layout.projectDirectory.file("src/main/composeResources/drawable/app_icon.png"))
            }
            macOS {
                iconFile.set(iconsDirectory.file("icon.icns"))
                bundleID = bundleId
                dockName = appName
                signing {
                    sign.set(macSigningIdentity.isPresent)
                    identity.set(macSigningIdentity)
                    keychain.set(providers.gradleProperty("macSigningKeychain"))
                }
                notarization {
                    appleID.set(providers.environmentVariable("NOTARIZATION_APPLE_ID"))
                    password.set(providers.environmentVariable("NOTARIZATION_PASSWORD"))
                    teamID.set(providers.environmentVariable("NOTARIZATION_TEAM_ID"))
                }
            }
        }
    }
}

val buildDeveloperTalkbackApk = tasks.register<BuildDeveloperTalkbackApk>("buildDeveloperTalkbackApk") {
    group = "build"
    description = "Builds the developer TalkBack debug APK from the third_party/talkback submodule."
    talkbackDirectory.set(rootProject.layout.projectDirectory.dir("third_party/talkback"))
    sources.from(
        fileTree(talkbackDirectory) {
            exclude(
                "**/build/**",
                "**/.gradle/**",
                "**/.cxx/**",
                ".idea/**",
                ".git",
                "local.properties",
                "braille/brltty/src/phone/res/raw/**",
                "braille/translate/src/phone/res/**",
            )
        },
    )
    signingKeystore.set(rootProject.layout.projectDirectory.file("signing/developer-talkback-debug.keystore"))
    signingInitScript.set(rootProject.layout.projectDirectory.file("signing/developer-talkback-signing.init.gradle.kts"))
    androidSdkPath.set(sdkPath)
    javaLauncher.set(javaToolchains.launcherFor { languageVersion = JavaLanguageVersion.of(17) })
    apk.set(talkbackDirectory.file("build/outputs/apk/phone/debug/talkback-phone-debug.apk"))
}

evaluationDependsOn(":mcpServer")

tasks.processResources {
    from(rootProject.layout.projectDirectory) {
        include("LICENSE", "NOTICE", "THIRD_PARTY_NOTICES.md")
        into("legal")
    }
    from(buildDeveloperTalkbackApk.map { it.apk }) {
        into("talkback")
        rename { "developer-talkback.apk" }
    }
    from(project(":mcpServer").tasks.named("distZip")) {
        into("talkback")
        rename { "talkback-mcp.zip" }
    }
}

tasks.withType<JavaExec>().configureEach {
    jvmArgs("--enable-native-access=ALL-UNNAMED")
}

dependencies {
    implementation(project(":shared"))
    implementation(project(":core"))
    implementation(platform(libs.koin.bom))
    implementation(libs.koin.core)
    implementation(libs.koin.compose)

    implementation(libs.compose.ui)
    implementation(libs.compose.components.resources)
    implementation(libs.kotlinx.coroutinesSwing)

    implementation(libs.compose.uiToolingPreview)
}
