package de.christophprenissl.talkbackdeveloperutil.mcp

import de.christophprenissl.talkbackdeveloperutil.core.domain.model.TalkbackCommand

object HelpGuide {
    const val TOOL_NAME = "help"
    const val PROMPT_NAME = "help"

    const val INSTRUCTIONS =
        "Remote control for the TalkBack screen reader on adb devices. " +
            "Call the $TOOL_NAME tool first when you are unsure how to use this server."

    val text: String = """
        Controls TalkBack on an Android device over adb and returns what it speaks.

        Tools
        - list_devices: connected devices and their state.
        - talkback_command: performs one command, returns whether it was performed, the effects, the speech and the focused element.
        - talkback_focused_element: the element that has focus now. Raise ancestor_depth to get ids from further up.
        - talkback_screen: every focusable element in focus order, without moving focus, with possible issues marked.
        - talkback_screenshot: picture of the device, to compare with the focus order.
        - talkback_events: buffered speech, hints, focused elements, commands and effects, oldest first. Filter with types and limit.
        Pass serial when several devices are connected.

        Walk a screen
        1. first_in_screen
        2. next, until the first element is spoken again
        3. activate to open a control, back to return

        Read a result
        - not performed: TalkBack refused, for example nothing to scroll.
        - performed, no effect observed: TalkBack did its part but the app showed no reaction. After activate, check that the control works.
        - effects: clicked, scrolled (with position when the app reports it), window changed.
        - hints such as "Double-tap to activate" come late and are kept apart from the speech.
        - talkback_screen shows what can get focus, not what is spoken. Walk with next to hear it.

        Commands
        ${TalkbackCommand.entries.joinToString(", ") { it.wireName }}
        Scroll names follow the finger: scroll_up moves the list forward, scroll_down back to the top.

        Find the source of an element
        Search the app code for its id, ancestorIds or label. Ids come from Semantics(identifier: ...) in Flutter, testTag with testTagsAsResourceId in Compose, android:id in Views.

        Troubleshooting
        - Command fails: install and enable the developer TalkBack with the desktop app. Only one TalkBack may be enabled.
        - Tutorial covers the screen after an install: send back.
        - read_from_top and read_from_current keep reading after the call returns: collect the rest with talkback_events.
        - Nothing spoken: read talkback_events, speech can arrive late. Raise wait_ms on slow screens.
        - No focused element: focus did not move, or the developer TalkBack is outdated.
        - Result says sent instead of performed: update the developer TalkBack.

        Agent skills for this server and for screen audits: npx skills add chris-prenissl/TalkbackDeveloperUtil
        Project: https://github.com/chris-prenissl/TalkbackDeveloperUtil
    """.trimIndent()
}
