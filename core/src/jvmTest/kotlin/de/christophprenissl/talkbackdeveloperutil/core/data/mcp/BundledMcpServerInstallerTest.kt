package de.christophprenissl.talkbackdeveloperutil.core.data.mcp

import de.christophprenissl.talkbackdeveloperutil.core.domain.Outcome
import kotlinx.coroutines.test.runTest
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.file.Files
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class BundledMcpServerInstallerTest {
    private val directory: File = Files.createTempDirectory("mcp-installer-test").toFile()

    @AfterTest
    fun cleanUp() {
        directory.deleteRecursively()
    }

    private fun zipOf(vararg entries: Pair<String, String>): ByteArray {
        val bytes = ByteArrayOutputStream()
        ZipOutputStream(bytes).use { zip ->
            entries.forEach { [name, content] ->
                zip.putNextEntry(ZipEntry(name))
                zip.write(content.encodeToByteArray())
                zip.closeEntry()
            }
        }
        return bytes.toByteArray()
    }

    private fun installerFor(archive: ByteArray?) =
        BundledMcpServerInstaller(directory) { archive?.let { ByteArrayInputStream(it) } }

    @Test
    fun reportsNotInstalledBeforeInstall() {
        val status = installerFor(zipOf()).status()

        assertFalse(status.isInstalled)
        assertEquals(File(directory, "talkback-mcp/bin/talkback-mcp").absolutePath, status.launcherPath)
    }

    @Test
    fun installExtractsAnExecutableLauncher() = runTest {
        val installer = installerFor(zipOf("talkback-mcp/bin/talkback-mcp" to "#!/bin/sh", "talkback-mcp/lib/a.jar" to "jar"))

        val outcome = installer.install()

        assertIs<Outcome.Success<*>>(outcome)
        assertTrue(installer.status().isInstalled)
        assertEquals("jar", File(directory, "talkback-mcp/lib/a.jar").readText())
    }

    @Test
    fun reinstallReplacesOldFiles() = runTest {
        installerFor(zipOf("talkback-mcp/bin/talkback-mcp" to "v1", "talkback-mcp/lib/old.jar" to "old")).install()

        installerFor(zipOf("talkback-mcp/bin/talkback-mcp" to "v2")).install()

        assertEquals("v2", File(directory, "talkback-mcp/bin/talkback-mcp").readText())
        assertFalse(File(directory, "talkback-mcp/lib/old.jar").exists())
    }

    @Test
    fun missingBundleFails() = runTest {
        val outcome = installerFor(null).install()

        assertIs<Outcome.Failure>(outcome)
    }

    @Test
    fun entriesEscapingTheInstallDirectoryAreRejected() = runTest {
        val outcome = installerFor(zipOf("../evil.txt" to "x")).install()

        assertIs<Outcome.Failure>(outcome)
        assertFalse(File(directory.parentFile, "evil.txt").exists())
    }
}
