import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import java.util.Properties
import javax.inject.Inject

plugins {
    alias(libs.plugins.kotlinJvm)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

@CacheableTask
abstract class BuildDeveloperTalkbackApk @Inject constructor(
    private val execOperations: ExecOperations,
) : DefaultTask() {
    @get:Internal
    abstract val talkbackDirectory: DirectoryProperty

    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val sources: ConfigurableFileCollection

    @get:Internal
    abstract val androidSdkPath: Property<String>

    @get:Nested
    abstract val javaLauncher: Property<JavaLauncher>

    @get:OutputFile
    abstract val apk: RegularFileProperty

    @TaskAction
    fun build() {
        val directory = talkbackDirectory.get().asFile
        check(directory.resolve("gradlew").isFile) {
            "third_party/talkback is empty. Run: git submodule update --init --depth 1"
        }
        execOperations.exec {
            workingDir = directory
            commandLine("./gradlew", "assemblePhoneDebug", "--console=plain")
            environment("JAVA_HOME", javaLauncher.get().metadata.installationPath.asFile.absolutePath)
            environment("ANDROID_HOME", androidSdkPath.get())
        }
        check(apk.get().asFile.isFile) { "TalkBack build did not produce ${apk.get().asFile}" }
    }
}

val talkbackDirectory = rootProject.layout.projectDirectory.dir("third_party/talkback")

val sdkPath = providers.environmentVariable("ANDROID_HOME")
    .orElse(providers.environmentVariable("ANDROID_SDK_ROOT"))
    .orElse(
        providers.fileContents(rootProject.layout.projectDirectory.file("local.properties")).asText.map { text ->
            Properties().apply { load(text.reader()) }.getProperty("sdk.dir").orEmpty()
        },
    )
    .orElse("${System.getProperty("user.home")}/Library/Android/sdk")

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
    androidSdkPath.set(sdkPath)
    javaLauncher.set(javaToolchains.launcherFor { languageVersion = JavaLanguageVersion.of(17) })
    apk.set(talkbackDirectory.file("build/outputs/apk/phone/debug/talkback-phone-debug.apk"))
}

tasks.processResources {
    from(buildDeveloperTalkbackApk.map { it.apk }) {
        into("talkback")
        rename { "developer-talkback.apk" }
    }
}

dependencies {
    implementation(project(":shared"))
    implementation(project(":core"))
    implementation(platform(libs.koin.bom))
    implementation(libs.koin.core)
    implementation(libs.koin.compose)

    implementation(libs.compose.ui)
    implementation(libs.kotlinx.coroutinesSwing)

    implementation(libs.compose.uiToolingPreview)
}

tasks.withType<JavaExec>().configureEach {
    jvmArgs("--enable-native-access=ALL-UNNAMED")
}

compose.desktop {
    application {
        mainClass = "de.christophprenissl.talkbackdeveloperutil.MainKt"
        jvmArgs("--enable-native-access=ALL-UNNAMED")

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = "de.christophprenissl.talkbackdeveloperutil"
            packageVersion = providers.gradleProperty("appVersion").getOrElse("1.0.0")
            modules("java.prefs", "jdk.unsupported")
        }
    }
}
