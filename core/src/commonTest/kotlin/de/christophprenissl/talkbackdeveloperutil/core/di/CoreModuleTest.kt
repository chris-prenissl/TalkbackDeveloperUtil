package de.christophprenissl.talkbackdeveloperutil.core.di

import de.christophprenissl.talkbackdeveloperutil.core.data.process.ProcessResult
import de.christophprenissl.talkbackdeveloperutil.core.data.process.ProcessRunner
import de.christophprenissl.talkbackdeveloperutil.core.domain.Outcome
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.TalkbackCommand
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.GetDevices
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.GetTalkbackStatus
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.InstallDeveloperTalkback
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.PerformTalkbackCommand
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.ReadTalkbackEvents
import de.christophprenissl.talkbackdeveloperutil.core.domain.usecase.SetDeveloperTalkbackEnabled
import kotlinx.coroutines.test.runTest
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import kotlin.test.Test
import kotlin.test.assertEquals

private class ScriptedRunner : ProcessRunner {
    val commands = mutableListOf<List<String>>()

    override suspend fun run(command: List<String>, timeoutMillis: Long): ProcessResult {
        commands += command
        val output = when {
            command.contains("devices") -> "List of devices attached\nemu\tdevice model:Pixel_9\n"
            command.any { it.startsWith("am broadcast") } -> "Broadcast completed: result=-1, data=\"ok\""
            command.any { it.startsWith("logcat -d") } -> "I/TalkbackRemote(1): {\"event\":\"speech\",\"text\":\"Home\"}"
            else -> ""
        }
        return ProcessResult(0, output, "")
    }
}

class CoreModuleTest {
    private val runner = ScriptedRunner()
    private val koin = koinApplication {
        modules(module { single<ProcessRunner> { runner } }, coreModule(adbPath = "custom-adb"))
    }.koin

    @Test
    fun resolvesEveryUseCase() {
        koin.get<GetDevices>()
        koin.get<PerformTalkbackCommand>()
        koin.get<GetTalkbackStatus>()
        koin.get<SetDeveloperTalkbackEnabled>()
        koin.get<InstallDeveloperTalkback>()
        koin.get<ReadTalkbackEvents>()
    }

    @Test
    fun wiresUseCasesThroughAdbWithTheConfiguredPath() = runTest {
        val outcome = koin.get<PerformTalkbackCommand>()(TalkbackCommand.Home)

        assertEquals(Outcome.Success(listOf("Home")), outcome)
        assertEquals(true, runner.commands.all { it.first() == "custom-adb" })
    }
}
