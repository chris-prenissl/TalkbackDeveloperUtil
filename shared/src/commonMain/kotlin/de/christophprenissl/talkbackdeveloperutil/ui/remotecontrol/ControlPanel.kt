package de.christophprenissl.talkbackdeveloperutil.ui.remotecontrol

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.TalkbackCommand
import de.christophprenissl.talkbackdeveloperutil.ui.theme.ControlButtonShape
import de.christophprenissl.talkbackdeveloperutil.ui.theme.Dimens

private const val LABEL_MAX_LINES = 2

@Composable
fun ControlPanel(enabled: Boolean, onCommand: (TalkbackCommand) -> Unit, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val columns = ((maxWidth + Dimens.ItemSpacing) / (Dimens.ControlButtonMinWidth + Dimens.ItemSpacing))
            .toInt()
            .coerceAtLeast(1)
        val buttonWidth = (maxWidth - Dimens.ItemSpacing * (columns - 1)) / columns
        Column(verticalArrangement = Arrangement.spacedBy(Dimens.SectionSpacing)) {
            commandGroups.forEach { group ->
                Column(verticalArrangement = Arrangement.spacedBy(Dimens.ItemSpacing)) {
                    Text(group.title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    group.commands.chunked(columns).forEach { rowCommands ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(Dimens.ItemSpacing),
                        ) {
                            rowCommands.forEach { command ->
                                ControlButton(
                                    command = command,
                                    enabled = enabled,
                                    emphasized = command == TalkbackCommand.Activate,
                                    onClick = { onCommand(command) },
                                    modifier = Modifier.width(buttonWidth).height(Dimens.ControlButtonHeight),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ControlButton(
    command: TalkbackCommand,
    enabled: Boolean,
    emphasized: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val presentation = command.presentation()
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
        tooltip = { PlainTooltip { Text(presentation.description) } },
        state = rememberTooltipState(),
        modifier = modifier,
    ) {
        Button(
            onClick = onClick,
            enabled = enabled,
            modifier = Modifier.fillMaxSize(),
            shape = ControlButtonShape,
            colors = if (emphasized) ButtonDefaults.buttonColors() else ButtonDefaults.filledTonalButtonColors(),
            contentPadding = PaddingValues(horizontal = Dimens.SpaceMedium, vertical = Dimens.SpaceSmall),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Icon(presentation.icon, contentDescription = null, modifier = Modifier.size(Dimens.IconLarge))
                Text(
                    text = presentation.label,
                    style = MaterialTheme.typography.labelMedium,
                    textAlign = TextAlign.Center,
                    maxLines = LABEL_MAX_LINES,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
