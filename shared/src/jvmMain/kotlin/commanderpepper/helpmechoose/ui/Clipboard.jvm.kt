package commanderpepper.helpmechoose.ui

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.platform.ClipEntry
import java.awt.datatransfer.StringSelection

// Compose for Desktop marks the Transferable-backed ClipEntry experimental; it's the only way to build one
@OptIn(ExperimentalComposeUiApi::class)
internal actual fun plainTextClipEntry(text: String): ClipEntry = ClipEntry(StringSelection(text))

// Desktops don't confirm a copy themselves
internal actual val systemConfirmsCopies: Boolean = false
