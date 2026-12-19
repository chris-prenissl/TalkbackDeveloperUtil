package de.christophprenissl.talkbackdeveloperutil.core.data.adb

import java.io.File

class AdbLocator(
    private val environment: Map<String, String> = System.getenv(),
    private val homeDirectory: File = File(System.getProperty("user.home")),
    private val isUsable: (File) -> Boolean = { it.isFile && it.canExecute() },
) {
    private companion object {
        const val ADB_PATH_VARIABLE = "ADB_PATH"
        const val PATH_VARIABLE = "PATH"
        val SDK_VARIABLES = listOf("ANDROID_HOME", "ANDROID_SDK_ROOT")
        val SDK_DIRECTORIES_IN_HOME = listOf("Library/Android/sdk", "Android/Sdk", "AppData/Local/Android/Sdk")
        val KNOWN_DIRECTORIES = listOf("/opt/homebrew/bin", "/usr/local/bin", "/usr/bin")
        const val PLATFORM_TOOLS = "platform-tools"
        const val FALLBACK_COMMAND = "adb"
    }

    private val executableName = if (System.getProperty("os.name").orEmpty().startsWith("Windows")) "adb.exe" else "adb"

    fun locate(): String =
        explicitPath() ?: candidates().firstOrNull(isUsable)?.absolutePath ?: FALLBACK_COMMAND

    private fun explicitPath(): String? = environment[ADB_PATH_VARIABLE]?.takeIf { it.isNotBlank() }

    private fun candidates(): Sequence<File> =
        (pathDirectories() + sdkPlatformToolsDirectories() + KNOWN_DIRECTORIES.asSequence().map(::File))
            .map { File(it, executableName) }

    private fun pathDirectories(): Sequence<File> =
        environment[PATH_VARIABLE].orEmpty()
            .split(File.pathSeparator)
            .filter { it.isNotBlank() }
            .map(::File)
            .asSequence()

    private fun sdkPlatformToolsDirectories(): Sequence<File> {
        val fromEnvironment = SDK_VARIABLES.mapNotNull { environment[it]?.takeIf(String::isNotBlank) }.map(::File)
        val fromHome = SDK_DIRECTORIES_IN_HOME.map { File(homeDirectory, it) }
        return (fromEnvironment + fromHome).map { File(it, PLATFORM_TOOLS) }.asSequence()
    }
}
