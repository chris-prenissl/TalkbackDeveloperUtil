package de.christophprenissl.talkbackdeveloperutil.buildlogic

import org.gradle.api.DefaultTask
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Classpath
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.Nested
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.TaskAction
import org.gradle.jvm.toolchain.JavaLauncher
import org.gradle.process.ExecOperations
import java.io.File
import java.util.zip.ZipFile
import javax.inject.Inject

@CacheableTask
abstract class BuildNativeExecutable @Inject constructor(
    private val execOperations: ExecOperations,
) : DefaultTask() {
    private companion object {
        const val MAX_BUILD_MEMORY = "-J-Xmx6g"
        val NATIVE_IMAGE_PATHS = listOf(
            "lib/svm/bin/native-image",
            "bin/native-image",
        )
        const val METADATA_PATH = "META-INF/native-image/reachability-metadata.json"
        const val CLASS_SUFFIX = ".class"
        val ANONYMOUS_CLASS = Regex("""\$\d""")
        const val SUPPORTED_SYSTEM = "Mac OS X"
        const val SUPPORTED_ARCHITECTURE = "aarch64"
    }

    @get:Classpath
    abstract val classpath: ConfigurableFileCollection

    @get:Input
    abstract val mainClass: Property<String>

    @get:Input
    abstract val reflectivePackages: ListProperty<String>

    @get:Nested
    abstract val javaLauncher: Property<JavaLauncher>

    @get:OutputFile
    abstract val executable: RegularFileProperty

    @TaskAction
    fun build() {
        check(System.getProperty("os.name") == SUPPORTED_SYSTEM && System.getProperty("os.arch") == SUPPORTED_ARCHITECTURE) {
            "The MCP server can only be built on a Mac with Apple Silicon."
        }
        val output = executable.get().asFile
        val metadataDirectory = writeReflectionMetadata()
        execOperations.exec {
            workingDir = output.parentFile
            commandLine(
                nativeImageCommand().absolutePath,
                MAX_BUILD_MEMORY,
                "-cp",
                (classpath.files + metadataDirectory).joinToString(File.pathSeparator),
                "-o",
                output.path,
                mainClass.get(),
            )
        }
        check(output.isFile) { "native-image did not produce $output" }
    }

    private fun writeReflectionMetadata(): File {
        val entries = reflectiveClasses().joinToString(",\n") { name ->
            """{"type":"$name","allDeclaredFields":true,"allDeclaredMethods":true}"""
        }
        temporaryDir.resolve(METADATA_PATH).apply {
            parentFile.mkdirs()
            writeText("""{"reflection":[$entries]}""")
        }
        return temporaryDir
    }

    private fun reflectiveClasses(): List<String> {
        val packagePaths = reflectivePackages.get().map { it.replace('.', '/') }
        return classpath.files.filter { it.isFile }.flatMap(::classEntries)
            .filter { it.substringBeforeLast('/') in packagePaths && !ANONYMOUS_CLASS.containsMatchIn(it) }
            .map { it.removeSuffix(CLASS_SUFFIX).replace('/', '.') }
            .sorted()
    }

    private fun classEntries(jar: File): List<String> =
        ZipFile(jar).use { zip ->
            zip.entries().asSequence().map { it.name }.filter { it.endsWith(CLASS_SUFFIX) }.toList()
        }

    private fun nativeImageCommand(): File {
        val installation = javaLauncher.get().metadata.installationPath.asFile
        return NATIVE_IMAGE_PATHS.map(installation::resolve).firstOrNull { it.isFile && it.length() > 0 }
            ?: error("$installation has no native-image. A GraalVM JDK is needed.")
    }
}
