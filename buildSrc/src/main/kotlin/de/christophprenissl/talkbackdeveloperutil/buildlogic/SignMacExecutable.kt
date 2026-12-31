package de.christophprenissl.talkbackdeveloperutil.buildlogic

import org.gradle.api.DefaultTask
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.process.ExecOperations
import org.gradle.work.DisableCachingByDefault
import javax.inject.Inject

@DisableCachingByDefault(because = "A signature belongs to the machine that holds the certificate")
abstract class SignMacExecutable @Inject constructor(
    private val execOperations: ExecOperations,
) : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val unsignedExecutable: RegularFileProperty

    @get:Input
    @get:Optional
    abstract val signingIdentity: Property<String>

    @get:Input
    @get:Optional
    abstract val signingKeychain: Property<String>

    @get:OutputFile
    abstract val signedExecutable: RegularFileProperty

    @TaskAction
    fun sign() {
        val target = signedExecutable.get().asFile
        unsignedExecutable.get().asFile.copyTo(target, overwrite = true)
        target.setExecutable(true)
        val identity = signingIdentity.orNull ?: return
        val keychain = signingKeychain.orNull?.let { listOf("--keychain", it) }.orEmpty()
        execOperations.exec {
            commandLine(
                listOf("codesign", "--force", "--timestamp", "--options", "runtime", "--sign", identity) +
                    keychain + target.absolutePath,
            )
        }
    }
}
