package de.christophprenissl.talkbackdeveloperutil.ui.remotecontrol

import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import de.christophprenissl.talkbackdeveloperutil.ui.theme.Dimens
import de.christophprenissl.talkbackdeveloperutil.ui.theme.Strings

@Composable
fun ReplaceInstallDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.widthIn(max = Dimens.ConfirmDialogMaxWidth),
        title = { Text(Strings.ReplaceInstall.TITLE) },
        text = { Text(Strings.ReplaceInstall.MESSAGE) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(Strings.ReplaceInstall.CONFIRM) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(Strings.ReplaceInstall.CANCEL) } },
    )
}
