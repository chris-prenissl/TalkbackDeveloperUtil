package de.christophprenissl.talkbackdeveloperutil.mcp

import de.christophprenissl.talkbackdeveloperutil.core.domain.model.TalkbackCommand

object HelpGuide {
    const val TOOL_NAME = "help"
    const val PROMPT_NAME = "help"

    const val INSTRUCTIONS =
        "Remote control for the TalkBack screen reader on adb devices. " +
            "Call the $TOOL_NAME tool first when you are unsure how to use this server."

    val text: String = """
        TalkBack Developer Util: help

        This server presses TalkBack actions on an Android device or emulator over adb and returns what TalkBack speaks, so you hear the screen like a screen reader user.

        Tools
        - $TOOL_NAME: this guide.
        - list_devices: adb devices and emulators with state and model.
        - talkback_command: perform one action and get the speech that follows. Optional: serial (needed with several devices), wait_ms (longest wait for speech, raise it for slow screens).
        - talkback_events: read the buffered speech and handled commands, oldest first. Pass clear=true to empty the buffer first, so the next read holds only new speech.

        Typical walk through a screen
        1. list_devices, and pick a device in state "device".
        2. talkback_command first_in_screen.
        3. talkback_command next, again and again. Read the speech after each call. Stop when the first element is spoken again or last_in_screen is reached.
        4. activate to follow a control, read the new screen the same way, then back.

        Commands
        ${TalkbackCommand.entries.joinToString(", ") { it.wireName }}
        scroll_up and scroll_down are named by finger direction: scroll_up moves a list forward, scroll_down back toward the top. page_forward and page_back are unambiguous.

        If a command is rejected or nothing happens
        - The developer TalkBack must be installed and enabled on the device. The desktop app does this: Install, then enable. Only one TalkBack may be enabled at a time.
        - A new install opens a one-time tutorial that covers the screen. Send back to dismiss it.
        - Speech can arrive a moment after the command. If a result looks empty, read talkback_events before concluding that nothing was spoken.

        Skills for agents
        Two skills teach an agent this server and how to audit a screen. Install them with:
        npx skills add chris-prenissl/TalkbackDeveloperUtil
        - talkback-remote-control: the tools, the commands and how to handle speech timing.
        - talkback-screen-audit: walks a screen and reports accessibility problems.

        More
        - Project: https://github.com/chris-prenissl/TalkbackDeveloperUtil
        - How TalkBack works: https://support.google.com/accessibility/android/answer/6283677
    """.trimIndent()
}
