package de.christophprenissl.talkbackdeveloperutil.core.data.talkback

import de.christophprenissl.talkbackdeveloperutil.core.data.adb.AdbClient
import de.christophprenissl.talkbackdeveloperutil.core.data.process.ProcessStreamer
import de.christophprenissl.talkbackdeveloperutil.core.domain.Outcome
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
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class AdbTalkbackRepository(
    private val adb: AdbClient,
    private val streamer: ProcessStreamer,
    private val adbPath: String,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
) : TalkbackRepository, AutoCloseable {
    private val connections = mutableMapOf<String, TalkbackConnection>()
    private val connectionLock = Mutex()

    override suspend fun connect(serial: String): Outcome<Unit> =
        if (connection(serial) != null) Outcome.Success(Unit)
        else Outcome.Failure("Could not open a live connection to $serial.")

    override suspend fun send(serial: String, command: TalkbackCommand): Outcome<Unit> {
        val connection = connection(serial)
            ?: return Outcome.Failure("Could not open a live connection to $serial.")
        return connection.remote.send(command)
    }

    override fun speech(serial: String): Flow<String> {
        val connection = connections[serial] ?: return emptyFlow()
        return connection.events.filterIsInstance<TalkbackEvent.Speech>().map { it.text.trim() }
    }

    override suspend fun events(serial: String): List<TalkbackEvent> = remote(serial).events()

    override suspend fun clearEvents(serial: String) = remote(serial).clearEvents()

    override suspend fun status(serial: String): TalkbackStatus = setup(serial).status()

    override suspend fun setDeveloperTalkbackEnabled(serial: String, enabled: Boolean): Outcome<Unit> =
        setup(serial).setDeveloperTalkbackEnabled(enabled)

    override suspend fun installDeveloperTalkback(serial: String, apkPath: String): Outcome<Unit> =
        setup(serial).installDeveloperTalkback(apkPath)

    override suspend fun uninstallDeveloperTalkback(serial: String): Outcome<Unit> =
        setup(serial).uninstallDeveloperTalkback()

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

    private fun remote(serial: String) = TalkbackRemote(adb.forDevice(serial))

    private fun setup(serial: String) = TalkbackSetup(adb.forDevice(serial))
}
