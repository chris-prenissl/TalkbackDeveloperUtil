package de.christophprenissl.talkbackdeveloperutil

import de.christophprenissl.talkbackdeveloperutil.presentation.remotecontrol.ClipboardWriter
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection

class AwtClipboardWriter : ClipboardWriter {
    override fun copy(text: String) {
        Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(text), null)
    }
}
