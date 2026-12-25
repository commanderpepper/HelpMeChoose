package commanderpepper.helpmechoose.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable

// Compose for Desktop can't read the system's accent colour, only light or dark mode
@Composable
internal actual fun deviceColorScheme(darkTheme: Boolean): ColorScheme? = null
