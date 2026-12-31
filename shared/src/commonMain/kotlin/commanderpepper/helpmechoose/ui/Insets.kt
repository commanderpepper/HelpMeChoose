package commanderpepper.helpmechoose.ui

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.runtime.Composable

/**
 * The space the gesture bar (or the navigation buttons) and the keyboard take at the bottom of the
 * window. The app's Scaffolds leave it out, so each screen puts it inside its scrolling content:
 * lists then scroll behind the bar and still end above it. It's zero on desktop.
 */
internal val BottomInsets: WindowInsets
    @Composable get() = WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom)
