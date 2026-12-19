package de.christophprenissl.talkbackdeveloperutil.core.adb

import de.christophprenissl.talkbackdeveloperutil.core.Capability
import de.christophprenissl.talkbackdeveloperutil.core.CommandResult
import de.christophprenissl.talkbackdeveloperutil.core.ScreenReaderBackend
import de.christophprenissl.talkbackdeveloperutil.core.ScreenReaderCommand

class AdbInputBackend(private val adb: AdbClient) : ScreenReaderBackend {
    override val name = "adb-input"
    override val capabilities = setOf(
        Capability.Navigate,
        Capability.Activate,
        Capability.Back,
        Capability.Home,
        Capability.TouchExplore,
        Capability.TypeText,
    )

    override suspend fun send(command: ScreenReaderCommand): CommandResult = when (command) {
        ScreenReaderCommand.Next -> swipe(forward = true)
        ScreenReaderCommand.Previous -> swipe(forward = false)
        ScreenReaderCommand.Activate -> withScreen { size ->
            val (x, y) = size.width / 2 to size.height / 2
            run("input tap $x $y; input tap $x $y")
        }
        ScreenReaderCommand.Back -> run("input keyevent KEYCODE_BACK")
        ScreenReaderCommand.Home -> run("input keyevent KEYCODE_HOME")
        is ScreenReaderCommand.TouchExplore -> run("input tap ${command.x} ${command.y}")
        is ScreenReaderCommand.TypeText -> run("input text ${escapeForInputText(command.text)}")
        is ScreenReaderCommand.Scroll ->
            CommandResult.Unsupported("Scrolling needs a two-finger gesture; adb input is single-pointer.")
    }

    private suspend fun swipe(forward: Boolean): CommandResult = withScreen { size ->
        val y = size.height / 2
        val from = size.width * (if (forward) 3 else 7) / 10
        val to = size.width * (if (forward) 7 else 3) / 10
        run("input swipe $from $y $to $y $SWIPE_DURATION_MS")
    }

    private suspend fun withScreen(block: suspend (ScreenSize) -> CommandResult): CommandResult {
        val size = adb.screenSize() ?: return CommandResult.Failure("Could not read screen size (no device?).")
        return block(size)
    }

    private suspend fun run(shellCommand: String): CommandResult {
        val result = adb.shell(shellCommand)
        return if (result.isSuccess) CommandResult.Success()
        else CommandResult.Failure(result.stderr.ifBlank { "adb exited with ${result.exitCode}" }.trim())
    }

    companion object {
        const val SWIPE_DURATION_MS = 80

        fun escapeForInputText(text: String): String =
            "'" + text.replace("'", "'\\''").replace(" ", "%s") + "'"
    }
}
