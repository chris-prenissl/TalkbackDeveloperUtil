package de.christophprenissl.talkbackdeveloperutil.ui.theme

import de.christophprenissl.talkbackdeveloperutil.core.domain.model.TalkbackCommand

object Strings {
    object App {
        const val TITLE = "Talkback Developer Util"
        const val OPEN_MENU = "Open menu"
        const val OPEN_MCP_SETUP = "MCP server setup"
        const val REFRESH_DEVICES = "Refresh devices"
        const val MUTE_SPEECH = "Mute TalkBack and show its output"
    }

    object Devices {
        const val TITLE = "Devices"
        const val EMPTY = "No devices found. Connect one over USB or start an emulator."
    }

    object Setup {
        const val TITLE = "Developer TalkBack"
        const val UNINSTALL = "Uninstall"
        const val DEBUG_ONLY_WARNING =
            "For debugging only! This build is signed with an debug key and logging is enabled"

        fun installSource(source: String) = "Install source: $source"
    }

    object ReplaceInstall {
        const val TITLE = "Replace the developer TalkBack?"
        const val MESSAGE =
            "The installed developer TalkBack was signed with a different key, so it cannot be updated in place. " +
                "Replacing it uninstalls it, which clears its settings, and installs the bundled build."
        const val CONFIRM = "Replace"
        const val CANCEL = "Cancel"
    }

    object Speech {
        const val TITLE = "What TalkBack says"
        const val EMPTY = "Press a button. Spoken output appears here."
        const val NOTHING_SPOKEN = "Nothing spoken"
        const val EXPORT_LOG = "Export log"
        const val CLEAR_HISTORY = "Clear history"
    }

    object Settings {
        const val TITLE = "Settings"
        const val SHOW_LOG = "Show TalkBack log"
        const val SHOW_LOG_HINT = "Hiding it keeps recording, so you can still export."
        const val CUSTOM_APK_LABEL = "Custom developer APK"
        const val CUSTOM_APK_HINT = "Leave empty to install the bundled build."
        const val EXPORT_LOG = "Export TalkBack log"
    }

    object Mcp {
        const val TITLE = "MCP server"
        const val INSTALLED = "Installed"
        const val NOT_INSTALLED = "Not installed"
        const val JAVA_HINT = "The server runs on your machine and needs Java 21 on the PATH of the AI tool."
        const val INTRO = "Add the server to your AI tool with one of these configs. Copy is available once the server is installed."
        const val CLOSE = "Close"

        fun addTo(clientName: String) = "Add to ${clientName.substringBefore(' ')}"

        fun copyConfig(clientName: String) = "Copy $clientName config"
    }

    object Commands {
        const val NAVIGATE = "Navigate"
        const val SYSTEM = "System"
        const val SCROLL = "Scroll"
        const val JUMP = "Jump"
        const val READ = "Read"

        fun label(command: TalkbackCommand): String = when (command) {
            TalkbackCommand.Next -> "Next"
            TalkbackCommand.Previous -> "Previous"
            TalkbackCommand.Activate -> "Activate"
            TalkbackCommand.LongActivate -> "Long press"
            TalkbackCommand.Back -> "Back"
            TalkbackCommand.Home -> "Home"
            TalkbackCommand.Overview -> "Recents"
            TalkbackCommand.Notifications -> "Notifications"
            TalkbackCommand.QuickSettings -> "Quick settings"
            TalkbackCommand.ScrollUp -> "Scroll up"
            TalkbackCommand.ScrollDown -> "Scroll down"
            TalkbackCommand.ScrollLeft -> "Scroll left"
            TalkbackCommand.ScrollRight -> "Scroll right"
            TalkbackCommand.PageForward -> "Page forward"
            TalkbackCommand.PageBack -> "Page back"
            TalkbackCommand.FirstInScreen -> "First item"
            TalkbackCommand.LastInScreen -> "Last item"
            TalkbackCommand.NextContainer -> "Next section"
            TalkbackCommand.PreviousContainer -> "Previous section"
            TalkbackCommand.NextWindow -> "Next window"
            TalkbackCommand.PreviousWindow -> "Previous window"
            TalkbackCommand.NextGranularity -> "Next unit"
            TalkbackCommand.PreviousGranularity -> "Previous unit"
            TalkbackCommand.ReadFromTop -> "Read from top"
            TalkbackCommand.ReadFromCurrent -> "Read from here"
        }

        fun description(command: TalkbackCommand): String = when (command) {
            TalkbackCommand.Next -> "Move focus to the next item"
            TalkbackCommand.Previous -> "Move focus to the previous item"
            TalkbackCommand.Activate -> "Double tap the focused item"
            TalkbackCommand.LongActivate -> "Double tap and hold the focused item"
            TalkbackCommand.Back -> "System back"
            TalkbackCommand.Home -> "Go to the home screen"
            TalkbackCommand.Overview -> "Open the recent apps overview"
            TalkbackCommand.Notifications -> "Open the notification shade"
            TalkbackCommand.QuickSettings -> "Open quick settings"
            TalkbackCommand.ScrollUp -> "Finger moves up: the list moves forward"
            TalkbackCommand.ScrollDown -> "Finger moves down: the list moves back toward the top"
            TalkbackCommand.ScrollLeft -> "Finger moves left"
            TalkbackCommand.ScrollRight -> "Finger moves right"
            TalkbackCommand.PageForward -> "Scroll one page forward"
            TalkbackCommand.PageBack -> "Scroll one page back"
            TalkbackCommand.FirstInScreen -> "Focus the first item on screen"
            TalkbackCommand.LastInScreen -> "Focus the last item on screen"
            TalkbackCommand.NextContainer -> "Jump to the next container"
            TalkbackCommand.PreviousContainer -> "Jump to the previous container"
            TalkbackCommand.NextWindow -> "Move to the next window"
            TalkbackCommand.PreviousWindow -> "Move to the previous window"
            TalkbackCommand.NextGranularity -> "Next reading granularity"
            TalkbackCommand.PreviousGranularity -> "Previous reading granularity"
            TalkbackCommand.ReadFromTop -> "Read the screen from the top"
            TalkbackCommand.ReadFromCurrent -> "Read from the focused item"
        }
    }
}
