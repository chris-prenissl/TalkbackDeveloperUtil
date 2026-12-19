package de.christophprenissl.talkbackdeveloperutil.core.data.mcp

import de.christophprenissl.talkbackdeveloperutil.core.domain.Outcome
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.McpServerStatus
import de.christophprenissl.talkbackdeveloperutil.core.domain.repository.McpServerInstaller
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.util.zip.ZipInputStream

class BundledMcpServerInstaller(
    private val installDirectory: File = defaultInstallDirectory(),
    private val bundledZip: () -> InputStream? = { BundledMcpServerInstaller::class.java.getResourceAsStream(RESOURCE_PATH) },
) : McpServerInstaller {
    private companion object {
        const val RESOURCE_PATH = "/talkback/talkback-mcp.zip"
        const val SERVER_DIRECTORY_NAME = "talkback-mcp"
        const val LAUNCHER_RELATIVE_PATH = "$SERVER_DIRECTORY_NAME/bin/talkback-mcp"
        const val MISSING_BUNDLE_MESSAGE = "This app was started without the MCP server. Start it through Gradle or use a packaged release."

        fun defaultInstallDirectory() = File(System.getProperty("user.home"), ".talkback-developer-util/mcp")
    }

    private val launcher = File(installDirectory, LAUNCHER_RELATIVE_PATH)

    override fun status() = McpServerStatus(launcher.absolutePath, launcher.isFile && launcher.canExecute())

    override suspend fun install(): Outcome<McpServerStatus> = withContext(Dispatchers.IO) {
        val zip = bundledZip() ?: return@withContext Outcome.Failure(MISSING_BUNDLE_MESSAGE)
        try {
            zip.use { replaceServerWith(it) }
            launcher.setExecutable(true)
            Outcome.Success(status())
        } catch (error: IOException) {
            Outcome.Failure(error.message ?: "Could not install the MCP server.")
        }
    }

    private fun replaceServerWith(zip: InputStream) {
        File(installDirectory, SERVER_DIRECTORY_NAME).deleteRecursively()
        installDirectory.mkdirs()
        val root = installDirectory.canonicalFile
        ZipInputStream(zip).use { entries ->
            generateSequence { entries.nextEntry }.forEach { entry ->
                val target = File(root, entry.name).canonicalFile
                if (!target.path.startsWith(root.path + File.separator)) throw IOException("Unsafe entry in MCP server archive: ${entry.name}")
                if (entry.isDirectory) target.mkdirs() else copyEntry(entries, target)
            }
        }
    }

    private fun copyEntry(source: InputStream, target: File) {
        target.parentFile.mkdirs()
        target.outputStream().use { source.copyTo(it) }
    }
}
