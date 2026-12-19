package de.christophprenissl.talkbackdeveloperutil.ui.remotecontrol

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AdsClick
import androidx.compose.material.icons.rounded.ArrowCircleLeft
import androidx.compose.material.icons.rounded.ArrowCircleRight
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ArrowUpward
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
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.TalkbackCommand
import de.christophprenissl.talkbackdeveloperutil.ui.theme.Strings

val commandGroups: List<CommandGroup> = listOf(
    CommandGroup(
        Strings.Commands.NAVIGATE,
        listOf(
            TalkbackCommand.Previous,
            TalkbackCommand.Next,
            TalkbackCommand.Activate,
            TalkbackCommand.LongActivate,
        ),
    ),
    CommandGroup(
        Strings.Commands.SYSTEM,
        listOf(
            TalkbackCommand.Back,
            TalkbackCommand.Home,
            TalkbackCommand.Overview,
            TalkbackCommand.Notifications,
            TalkbackCommand.QuickSettings,
        ),
    ),
    CommandGroup(
        Strings.Commands.SCROLL,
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
        Strings.Commands.JUMP,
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
        Strings.Commands.READ,
        listOf(
            TalkbackCommand.PreviousGranularity,
            TalkbackCommand.NextGranularity,
            TalkbackCommand.ReadFromTop,
            TalkbackCommand.ReadFromCurrent,
        ),
    ),
)

data class CommandPresentation(val label: String, val description: String, val icon: ImageVector)

data class CommandGroup(val title: String, val commands: List<TalkbackCommand>)

fun TalkbackCommand.presentation(): CommandPresentation =
    CommandPresentation(Strings.Commands.label(this), Strings.Commands.description(this), icon())

private fun TalkbackCommand.icon(): ImageVector = when (this) {
    TalkbackCommand.Next -> Icons.Rounded.SkipNext
    TalkbackCommand.Previous -> Icons.Rounded.SkipPrevious
    TalkbackCommand.Activate -> Icons.Rounded.TouchApp
    TalkbackCommand.LongActivate -> Icons.Rounded.AdsClick
    TalkbackCommand.Back -> Icons.AutoMirrored.Rounded.ArrowBack
    TalkbackCommand.Home -> Icons.Rounded.Home
    TalkbackCommand.Overview -> Icons.Rounded.ViewCarousel
    TalkbackCommand.Notifications -> Icons.Rounded.Notifications
    TalkbackCommand.QuickSettings -> Icons.Rounded.Tune
    TalkbackCommand.ScrollUp -> Icons.Rounded.ArrowUpward
    TalkbackCommand.ScrollDown -> Icons.Rounded.ArrowDownward
    TalkbackCommand.ScrollLeft -> Icons.AutoMirrored.Rounded.KeyboardArrowLeft
    TalkbackCommand.ScrollRight -> Icons.AutoMirrored.Rounded.KeyboardArrowRight
    TalkbackCommand.PageForward -> Icons.Rounded.KeyboardDoubleArrowDown
    TalkbackCommand.PageBack -> Icons.Rounded.KeyboardDoubleArrowUp
    TalkbackCommand.FirstInScreen -> Icons.Rounded.VerticalAlignTop
    TalkbackCommand.LastInScreen -> Icons.Rounded.VerticalAlignBottom
    TalkbackCommand.NextContainer -> Icons.Rounded.FastForward
    TalkbackCommand.PreviousContainer -> Icons.Rounded.FastRewind
    TalkbackCommand.NextWindow -> Icons.Rounded.ArrowCircleRight
    TalkbackCommand.PreviousWindow -> Icons.Rounded.ArrowCircleLeft
    TalkbackCommand.NextGranularity -> Icons.Rounded.ExpandMore
    TalkbackCommand.PreviousGranularity -> Icons.Rounded.ExpandLess
    TalkbackCommand.ReadFromTop -> Icons.Rounded.PlayCircle
    TalkbackCommand.ReadFromCurrent -> Icons.Rounded.PlayArrow
}
