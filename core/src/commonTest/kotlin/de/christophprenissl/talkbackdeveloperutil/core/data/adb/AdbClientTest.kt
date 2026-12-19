package de.christophprenissl.talkbackdeveloperutil.core.data.adb

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AdbClientTest {
    @Test
    fun parsesDevices() {
        val out = """
            List of devices attached
            emulator-5554          device product:sdk model:Pixel_8 device:emu transport_id:1
            R5CT123                unauthorized transport_id:2

        """.trimIndent()
        val devices = AdbClient.parseDevices(out)
        assertEquals(2, devices.size)
        assertEquals("Pixel_8", devices[0].details["model"])
        assertTrue(devices[0].isReady)
        assertFalse(devices[1].isReady)
    }
}
