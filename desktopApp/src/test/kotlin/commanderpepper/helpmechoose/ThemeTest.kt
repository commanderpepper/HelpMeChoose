package commanderpepper.helpmechoose

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import commanderpepper.helpmechoose.ui.theme.BackgroundDark
import commanderpepper.helpmechoose.ui.theme.HMCTheme
import commanderpepper.helpmechoose.ui.theme.Primary
import commanderpepper.helpmechoose.ui.theme.PrimaryDark
import commanderpepper.helpmechoose.ui.theme.Surface
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

/** Desktop has no system accent colour, so it uses the app's own light or dark palette. */
@OptIn(ExperimentalTestApi::class)
class ThemeTest {

    private fun colorsFor(darkTheme: Boolean): ColorScheme {
        lateinit var colors: ColorScheme
        runComposeUiTest {
            setContent { HMCTheme(darkTheme = darkTheme) { colors = MaterialTheme.colorScheme } }
            waitForIdle()
        }
        return colors
    }

    @Test
    fun lightModeUsesTheLightPalette() {
        val colors = colorsFor(darkTheme = false)
        assertEquals(Primary, colors.primary)
        assertEquals(Surface, colors.surface)
    }

    @Test
    fun darkModeUsesTheDarkPalette() {
        val colors = colorsFor(darkTheme = true)
        assertEquals(PrimaryDark, colors.primary)
        assertEquals(BackgroundDark, colors.background)
    }

    @Test
    fun cardsDontFallBackToMaterialsDefaultPurple() {
        // Material's baseline light surfaceContainerHighest; the palette blends its own instead
        val baseline = androidx.compose.material3.lightColorScheme().surfaceContainerHighest
        assertNotEquals(baseline, colorsFor(darkTheme = false).surfaceContainerHighest)
    }
}
