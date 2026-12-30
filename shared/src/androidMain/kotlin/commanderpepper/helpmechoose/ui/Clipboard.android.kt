package commanderpepper.helpmechoose.ui

import android.content.ClipData
import android.os.Build
import androidx.compose.ui.platform.ClipEntry

internal actual fun plainTextClipEntry(text: String): ClipEntry =
    ClipEntry(ClipData.newPlainText("Help Me Choose list", text))

internal actual val systemConfirmsCopies: Boolean
    get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
