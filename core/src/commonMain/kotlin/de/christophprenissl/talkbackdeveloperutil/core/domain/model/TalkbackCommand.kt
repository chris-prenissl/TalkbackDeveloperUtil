package de.christophprenissl.talkbackdeveloperutil.core.domain.model

enum class TalkbackCommand(val wireName: String) {
    Next("next"),
    Previous("previous"),
    Activate("activate"),
    LongActivate("long_activate"),
    Back("back"),
    Home("home"),
    Overview("overview"),
    Notifications("notifications"),
    QuickSettings("quick_settings"),
    ScrollUp("scroll_up"),
    ScrollDown("scroll_down"),
    ScrollLeft("scroll_left"),
    ScrollRight("scroll_right"),
    PageForward("page_forward"),
    PageBack("page_back"),
    FirstInScreen("first_in_screen"),
    LastInScreen("last_in_screen"),
    NextContainer("next_container"),
    PreviousContainer("previous_container"),
    NextWindow("next_window"),
    PreviousWindow("previous_window"),
    NextGranularity("next_granularity"),
    PreviousGranularity("previous_granularity"),
    ReadFromTop("read_from_top"),
    ReadFromCurrent("read_from_current");

    companion object {
        fun fromWireName(wireName: String): TalkbackCommand? = entries.firstOrNull { it.wireName == wireName }
    }
}
