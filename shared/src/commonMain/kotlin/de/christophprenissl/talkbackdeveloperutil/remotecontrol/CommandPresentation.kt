package de.christophprenissl.talkbackdeveloperutil.remotecontrol

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AdsClick
import androidx.compose.material.icons.rounded.ArrowCircleLeft
import androidx.compose.material.icons.rounded.ArrowCircleRight
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.KeyboardDoubleArrowDown
import androidx.compose.material.icons.rounded.KeyboardDoubleArrowUp
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerticalAlignBottom
import androidx.compose.material.icons.rounded.VerticalAlignTop
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.ui.graphics.vector.ImageVector
import de.christophprenissl.talkbackdeveloperutil.core.remote.TalkbackCommand

data class CommandPresentation(val label: String, val description: String, val icon: ImageVector)

data class CommandGroup(val title: String, val commands: List<TalkbackCommand>)

val commandGroups: List<CommandGroup> = listOf(
    CommandGroup(
        "Navigate",
        listOf(
            TalkbackCommand.Previous,
            TalkbackCommand.Next,
            TalkbackCommand.Activate,
            TalkbackCommand.LongActivate,
        ),
    ),
    CommandGroup(
        "System",
        listOf(
            TalkbackCommand.Back,
            TalkbackCommand.Home,
            TalkbackCommand.Overview,
            TalkbackCommand.Notifications,
            TalkbackCommand.QuickSettings,
        ),
    ),
    CommandGroup(
        "Scroll",
        listOf(
            TalkbackCommand.ScrollUp,
            TalkbackCommand.ScrollDown,
            TalkbackCommand.ScrollLeft,
            TalkbackCommand.ScrollRight,
            TalkbackCommand.PageBack,
            TalkbackCommand.PageForward,
        ),
    ),
    CommandGroup(
        "Jump",
        listOf(
            TalkbackCommand.FirstInScreen,
            TalkbackCommand.LastInScreen,
            TalkbackCommand.PreviousContainer,
            TalkbackCommand.NextContainer,
            TalkbackCommand.PreviousWindow,
            TalkbackCommand.NextWindow,
        ),
    ),
    CommandGroup(
        "Read",
        listOf(
            TalkbackCommand.PreviousGranularity,
            TalkbackCommand.NextGranularity,
            TalkbackCommand.ReadFromTop,
            TalkbackCommand.ReadFromCurrent,
        ),
    ),
)

fun TalkbackCommand.presentation(): CommandPresentation = when (this) {
    TalkbackCommand.Next -> CommandPresentation("Next", "Move focus to the next item", Icons.Rounded.SkipNext)
    TalkbackCommand.Previous -> CommandPresentation("Previous", "Move focus to the previous item", Icons.Rounded.SkipPrevious)
    TalkbackCommand.Activate -> CommandPresentation("Activate", "Double tap the focused item", Icons.Rounded.TouchApp)
    TalkbackCommand.LongActivate -> CommandPresentation("Long press", "Double tap and hold the focused item", Icons.Rounded.AdsClick)
    TalkbackCommand.Back -> CommandPresentation("Back", "System back", Icons.AutoMirrored.Rounded.ArrowBack)
    TalkbackCommand.Home -> CommandPresentation("Home", "Go to the home screen", Icons.Rounded.Home)
    TalkbackCommand.Overview -> CommandPresentation("Recents", "Open the recent apps overview", Icons.Rounded.ViewCarousel)
    TalkbackCommand.Notifications -> CommandPresentation("Notifications", "Open the notification shade", Icons.Rounded.Notifications)
    TalkbackCommand.QuickSettings -> CommandPresentation("Quick settings", "Open quick settings", Icons.Rounded.Tune)
    TalkbackCommand.ScrollUp -> CommandPresentation("Scroll up", "Finger moves up: the list moves forward", Icons.Rounded.ArrowUpward)
    TalkbackCommand.ScrollDown -> CommandPresentation("Scroll down", "Finger moves down: the list moves back toward the top", Icons.Rounded.ArrowDownward)
    TalkbackCommand.ScrollLeft -> CommandPresentation("Scroll left", "Finger moves left", Icons.AutoMirrored.Rounded.KeyboardArrowLeft)
    TalkbackCommand.ScrollRight -> CommandPresentation("Scroll right", "Finger moves right", Icons.AutoMirrored.Rounded.KeyboardArrowRight)
    TalkbackCommand.PageForward -> CommandPresentation("Page forward", "Scroll one page forward", Icons.Rounded.KeyboardDoubleArrowDown)
    TalkbackCommand.PageBack -> CommandPresentation("Page back", "Scroll one page back", Icons.Rounded.KeyboardDoubleArrowUp)
    TalkbackCommand.FirstInScreen -> CommandPresentation("First item", "Focus the first item on screen", Icons.Rounded.VerticalAlignTop)
    TalkbackCommand.LastInScreen -> CommandPresentation("Last item", "Focus the last item on screen", Icons.Rounded.VerticalAlignBottom)
    TalkbackCommand.NextContainer -> CommandPresentation("Next section", "Jump to the next container", Icons.Rounded.FastForward)
    TalkbackCommand.PreviousContainer -> CommandPresentation("Previous section", "Jump to the previous container", Icons.Rounded.FastRewind)
    TalkbackCommand.NextWindow -> CommandPresentation("Next window", "Move to the next window", Icons.Rounded.ArrowCircleRight)
    TalkbackCommand.PreviousWindow -> CommandPresentation("Previous window", "Move to the previous window", Icons.Rounded.ArrowCircleLeft)
    TalkbackCommand.NextGranularity -> CommandPresentation("Next unit", "Next reading granularity", Icons.Rounded.ExpandMore)
    TalkbackCommand.PreviousGranularity -> CommandPresentation("Previous unit", "Previous reading granularity", Icons.Rounded.ExpandLess)
    TalkbackCommand.ReadFromTop -> CommandPresentation("Read from top", "Read the screen from the top", Icons.Rounded.PlayCircle)
    TalkbackCommand.ReadFromCurrent -> CommandPresentation("Read from here", "Read from the focused item", Icons.Rounded.PlayArrow)
}
