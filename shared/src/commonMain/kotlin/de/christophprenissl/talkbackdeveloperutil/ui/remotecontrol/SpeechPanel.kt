package de.christophprenissl.talkbackdeveloperutil.ui.remotecontrol

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import de.christophprenissl.talkbackdeveloperutil.presentation.remotecontrol.FocusedNodeItem
import de.christophprenissl.talkbackdeveloperutil.presentation.remotecontrol.SpokenItem
import de.christophprenissl.talkbackdeveloperutil.ui.theme.Dimens
import de.christophprenissl.talkbackdeveloperutil.ui.theme.Strings

private const val NARROW_HISTORY_COUNT = 5

@Composable
fun SpeechPanel(
    history: List<SpokenItem>,
    onClear: () -> Unit,
    onExport: () -> Unit,
    modifier: Modifier = Modifier,
    scrollable: Boolean = false,
) {
    val listState = rememberLazyListState()
    LaunchedEffect(history.firstOrNull()?.id) {
        listState.scrollToItem(0)
    }
    Panel(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(Strings.Speech.TITLE, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            IconButton(onClick = onExport, enabled = history.isNotEmpty()) {
                Icon(Icons.Rounded.FileDownload, contentDescription = Strings.Speech.EXPORT_LOG)
            }
            IconButton(onClick = onClear, enabled = history.isNotEmpty()) {
                Icon(Icons.Rounded.DeleteSweep, contentDescription = Strings.Speech.CLEAR_HISTORY)
            }
        }
        when {
            history.isEmpty() -> HelperText(Strings.Speech.EMPTY)
            scrollable -> LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f, fill = false),
                verticalArrangement = Arrangement.spacedBy(Dimens.ItemSpacing),
            ) {
                items(history, key = SpokenItem::id) { entry ->
                    SpokenItemCard(entry, latest = entry == history.first())
                }
            }
            else -> Column(verticalArrangement = Arrangement.spacedBy(Dimens.ItemSpacing)) {
                history.take(NARROW_HISTORY_COUNT).forEachIndexed { index, entry ->
                    SpokenItemCard(entry, latest = index == 0)
                }
            }
        }
    }
}

@Composable
private fun SpokenItemCard(entry: SpokenItem, latest: Boolean) {
    val presentation = entry.command.presentation()
    val containerColor = if (latest) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh
    Card(colors = CardDefaults.cardColors(containerColor = containerColor), modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(Dimens.CompactPadding),
            horizontalArrangement = Arrangement.spacedBy(Dimens.PanelSpacing),
            verticalAlignment = Alignment.Top,
        ) {
            Box(
                modifier = Modifier
                    .size(Dimens.IconBadge)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface),
                contentAlignment = Alignment.Center,
            ) {
                Icon(presentation.icon, contentDescription = null, modifier = Modifier.size(Dimens.IconSmall))
            }
            Column(verticalArrangement = Arrangement.spacedBy(Dimens.TextSpacing)) {
                Text(presentation.label, style = MaterialTheme.typography.labelSmall)
                if (entry.lines.isEmpty()) {
                    Text(Strings.Speech.NOTHING_SPOKEN, style = MaterialTheme.typography.bodyMedium, fontStyle = FontStyle.Italic)
                } else {
                    entry.lines.forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
                }
                entry.focusedNode?.let { FocusedNodeDetails(it) }
            }
        }
    }
}

@Composable
private fun FocusedNodeDetails(node: FocusedNodeItem) {
    SelectionContainer {
        Column(verticalArrangement = Arrangement.spacedBy(Dimens.TextSpacing)) {
            Text(node.title, style = MaterialTheme.typography.labelMedium, fontFamily = FontFamily.Monospace)
            HelperText(node.details, fontFamily = FontFamily.Monospace)
        }
    }
}
