package de.christophprenissl.talkbackdeveloperutil.core.remote

import de.christophprenissl.talkbackdeveloperutil.core.CommandResult
import de.christophprenissl.talkbackdeveloperutil.core.ProcessRunner
import de.christophprenissl.talkbackdeveloperutil.core.adb.AdbClient
import de.christophprenissl.talkbackdeveloperutil.core.adb.AdbDevice
import de.christophprenissl.talkbackdeveloperutil.core.adb.DeviceSelection
import de.christophprenissl.talkbackdeveloperutil.core.adb.DeviceSelector
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

sealed interface CommandOutcome {
    data class Delivered(val spoken: List<String>) : CommandOutcome
    data class Failed(val message: String) : CommandOutcome
}

class TalkbackController(runner: ProcessRunner, adbPath: String = "adb") {
    private val adb = AdbClient(runner, adbPath)

    suspend fun devices(): List<AdbDevice> = adb.devices()

    suspend fun perform(
        command: TalkbackCommand,
        serial: String? = null,
        timeout: Duration = DEFAULT_SPEECH_TIMEOUT,
    ): CommandOutcome {
        val remote = remoteFor(serial).getOrElse { return CommandOutcome.Failed(it.message.orEmpty()) }
        remote.clearEvents()
        val result = remote.send(command)
        if (result !is CommandResult.Success) return CommandOutcome.Failed(describe(result))
        val spoken = remote.awaitSpeech(timeout).map { it.text.trim() }
        return CommandOutcome.Delivered(spoken)
    }

    suspend fun events(serial: String? = null, clear: Boolean = false): Result<List<RemoteEvent>> =
        remoteFor(serial).map { remote ->
            remote.events().also { if (clear) remote.clearEvents() }
        }

    suspend fun status(serial: String? = null): Result<TalkbackStatus> =
        setupFor(serial).map { it.status() }

    suspend fun setDeveloperTalkbackEnabled(enabled: Boolean, serial: String? = null): CommandOutcome =
        runSetup(serial) { it.setDeveloperTalkbackEnabled(enabled) }

    suspend fun installDeveloperTalkback(apkPath: String, serial: String? = null): CommandOutcome =
        runSetup(serial) { it.installDeveloperTalkback(apkPath) }

    private suspend fun runSetup(serial: String?, action: suspend (TalkbackSetup) -> CommandResult): CommandOutcome {
        val setup = setupFor(serial).getOrElse { return CommandOutcome.Failed(it.message.orEmpty()) }
        val result = action(setup)
        return if (result is CommandResult.Success) CommandOutcome.Delivered(emptyList())
        else CommandOutcome.Failed(describe(result))
    }

    private suspend fun setupFor(serial: String?): Result<TalkbackSetup> =
        deviceClientFor(serial).map(::TalkbackSetup)

    private suspend fun remoteFor(requestedSerial: String?): Result<TalkbackRemote> =
        deviceClientFor(requestedSerial).map(::TalkbackRemote)

    private suspend fun deviceClientFor(requestedSerial: String?): Result<AdbClient> =
        when (val selection = DeviceSelector.select(adb.devices(), requestedSerial)) {
            is DeviceSelection.Selected -> Result.success(adb.forDevice(selection.serial))
            is DeviceSelection.Unavailable -> Result.failure(IllegalStateException(selection.reason))
        }

    private fun describe(result: CommandResult): String = when (result) {
        is CommandResult.Success -> result.detail.orEmpty()
        is CommandResult.Failure -> result.message
        is CommandResult.Unsupported -> result.reason
    }

    companion object {
        val DEFAULT_SPEECH_TIMEOUT: Duration = 3000.milliseconds
    }
}
