package de.christophprenissl.talkbackdeveloperutil.core.data.talkback

import de.christophprenissl.talkbackdeveloperutil.core.data.adb.AdbClient
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class TalkbackDevice(val setup: TalkbackSetup, val remote: TalkbackRemote)

class TalkbackDevices(private val adb: AdbClient) {
    private val devices = mutableMapOf<String, TalkbackDevice>()
    private val lock = Mutex()

    suspend fun of(serial: String): TalkbackDevice =
        lock.withLock {
            devices.getOrPut(serial) {
                val deviceAdb = adb.forDevice(serial)
                TalkbackDevice(setup = TalkbackSetup(deviceAdb), remote = TalkbackRemote(deviceAdb))
            }
        }
}
