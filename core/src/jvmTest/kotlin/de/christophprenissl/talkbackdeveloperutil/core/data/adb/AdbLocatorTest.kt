package de.christophprenissl.talkbackdeveloperutil.core.data.adb

import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

class AdbLocatorTest {
    private val root: File = Files.createTempDirectory("adb-locator-test").toFile()
    private val home = File(root, "home").apply { mkdirs() }

    @AfterTest
    fun cleanUp() {
        root.deleteRecursively()
    }

    private fun fakeAdbIn(directory: File): File {
        directory.mkdirs()
        return File(directory, "adb").apply {
            writeText("#!/bin/sh")
            setExecutable(true)
        }
    }

    private fun locator(environment: Map<String, String>) = AdbLocator(environment, home)

    @Test
    fun explicitAdbPathWins() {
        val onPath = fakeAdbIn(File(root, "bin"))

        val located = locator(mapOf("ADB_PATH" to "/custom/adb", "PATH" to onPath.parent)).locate()

        assertEquals("/custom/adb", located)
    }

    @Test
    fun findsAdbOnThePath() {
        val onPath = fakeAdbIn(File(root, "bin"))

        assertEquals(onPath.absolutePath, locator(mapOf("PATH" to "/nowhere:${onPath.parent}")).locate())
    }

    @Test
    fun findsAdbInTheSdkFromTheEnvironmentWhenThePathIsMinimal() {
        val sdk = File(root, "sdk")
        val inSdk = fakeAdbIn(File(sdk, "platform-tools"))

        val located = locator(mapOf("PATH" to "/usr/bin:/bin", "ANDROID_HOME" to sdk.path)).locate()

        assertEquals(inSdk.absolutePath, located)
    }

    @Test
    fun findsAdbInTheDefaultSdkFolderInTheHomeDirectory() {
        val inHomeSdk = fakeAdbIn(File(home, "Library/Android/sdk/platform-tools"))

        assertEquals(inHomeSdk.absolutePath, locator(emptyMap()).locate())
    }

    @Test
    fun fallsBackToTheCommandNameWhenNothingIsFound() {
        assertEquals("adb", AdbLocator(emptyMap(), home) { false }.locate())
    }
}
