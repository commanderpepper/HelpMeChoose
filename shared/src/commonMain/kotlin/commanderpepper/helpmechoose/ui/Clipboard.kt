package commanderpepper.helpmechoose.ui

import androidx.compose.ui.platform.ClipEntry

/** A clipboard entry holding plain [text]. */
internal expect fun plainTextClipEntry(text: String): ClipEntry

/**
 * The system shows its own confirmation when something is copied (Android 13 and later), so the
 * app shouldn't show a second one.
 */
internal expect val systemConfirmsCopies: Boolean
