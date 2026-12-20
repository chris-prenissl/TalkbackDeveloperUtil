package de.christophprenissl.talkbackdeveloperutil.buildlogic

import org.gradle.api.DefaultTask
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.Nested
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.jvm.toolchain.JavaLauncher
import org.gradle.process.ExecOperations
import javax.inject.Inject

@CacheableTask
abstract class BuildDeveloperTalkbackApk @Inject constructor(
    private val execOperations: ExecOperations,
) : DefaultTask() {
    private companion object {
        const val NOTARIZATION_VARIABLE_PREFIX = "NOTARIZATION_"
    }

    @get:Internal
    abstract val talkbackDirectory: DirectoryProperty

    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val sources: ConfigurableFileCollection

    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val signingKeystore: RegularFileProperty

    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val signingInitScript: RegularFileProperty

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
            commandLine(
                "./gradlew",
                "assemblePhoneDebug",
                "--init-script",
                signingInitScript.get().asFile.absolutePath,
                "-PdeveloperTalkbackKeystore=${signingKeystore.get().asFile.absolutePath}",
                "--console=plain",
            )
            environment.keys.removeAll { it.startsWith(NOTARIZATION_VARIABLE_PREFIX) }
            environment("JAVA_HOME", javaLauncher.get().metadata.installationPath.asFile.absolutePath)
            environment("ANDROID_HOME", androidSdkPath.get())
        }
        check(apk.get().asFile.isFile) { "TalkBack build did not produce ${apk.get().asFile}" }
    }
}
