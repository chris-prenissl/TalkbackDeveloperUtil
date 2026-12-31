package de.christophprenissl.talkbackdeveloperutil.core.data.talkback

import de.christophprenissl.talkbackdeveloperutil.core.data.process.ProcessStreamer
import de.christophprenissl.talkbackdeveloperutil.core.domain.Outcome
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.FocusedNode
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.LoggedEvent
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.ScreenSnapshot
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.Screenshot
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.TalkbackCommand
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.TalkbackEvent
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.TalkbackStatus
import de.christophprenissl.talkbackdeveloperutil.core.domain.repository.TalkbackRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class AdbTalkbackRepository(
    private val devices: TalkbackDevices,
    private val streamer: ProcessStreamer,
    private val adbPath: String,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
) : TalkbackRepository, AutoCloseable {
    private val connections = mutableMapOf<String, TalkbackConnection>()
    private val connectionLock = Mutex()

    override suspend fun connect(serial: String): Outcome<Unit> =
        if (connection(serial) != null) Outcome.Success(Unit)
        else Outcome.Failure("Could not open a live connection to $serial.")

    override suspend fun send(serial: String, command: TalkbackCommand): Outcome<Boolean?> {
        val connection = connection(serial)
            ?: return Outcome.Failure("Could not open a live connection to $serial.")
        return connection.remote.send(command)
    }

    override fun liveEvents(serial: String): Flow<TalkbackEvent> =
        connections[serial]?.events ?: emptyFlow()

    override suspend fun focusedNode(serial: String, ancestorDepth: Int): Outcome<FocusedNode?> {
        val connection = connection(serial)
            ?: return Outcome.Failure("Could not open a live connection to $serial.")
        return connection.remote.focusedNode(ancestorDepth)
    }

    override suspend fun screen(serial: String): Outcome<ScreenSnapshot> = devices.of(serial).remote.screen()

    override suspend fun screenshot(serial: String): Outcome<Screenshot> = devices.of(serial).remote.screenshot()

    override suspend fun events(serial: String): List<LoggedEvent> = devices.of(serial).remote.events()

    override suspend fun clearEvents(serial: String) = devices.of(serial).remote.clearEvents()

    override suspend fun status(serial: String): TalkbackStatus {
        val device = devices.of(serial)
        val status = device.setup.status()
        val speechMuted = status.developerTalkbackEnabled && (openRemote(serial) ?: device.remote).speechMuted()
        return status.copy(speechMuted = speechMuted)
    }

    override suspend fun setSpeechMuted(serial: String, muted: Boolean): Outcome<Unit> {
        val connection = connection(serial)
            ?: return Outcome.Failure("Could not open a live connection to $serial.")
        return connection.remote.setSpeechMuted(muted)
    }

    override suspend fun setDeveloperTalkbackEnabled(serial: String, enabled: Boolean): Outcome<Unit> =
        devices.of(serial).setup.setDeveloperTalkbackEnabled(enabled)

    override suspend fun installDeveloperTalkback(
        serial: String,
        apkPath: String,
        replaceIfSignedDifferently: Boolean,
    ): Outcome<Unit> = devices.of(serial).setup.installDeveloperTalkback(apkPath, replaceIfSignedDifferently)

    override suspend fun uninstallDeveloperTalkback(serial: String): Outcome<Unit> =
        devices.of(serial).setup.uninstallDeveloperTalkback()

    override fun close() {
        connections.values.forEach { it.close() }
        connections.clear()
        scope.cancel()
    }

    private suspend fun connection(serial: String): TalkbackConnection? =
        connectionLock.withLock {
            val existing = connections[serial]
            if (existing != null && existing.isOpen) return@withLock existing
            existing?.close()
            TalkbackConnection.open(streamer, adbPath, serial, scope)
                .also { opened -> if (opened != null) connections[serial] = opened else connections.remove(serial) }
        }

    private fun openRemote(serial: String): TalkbackRemote? =
        connections[serial]?.takeIf { it.isOpen }?.remote
}
