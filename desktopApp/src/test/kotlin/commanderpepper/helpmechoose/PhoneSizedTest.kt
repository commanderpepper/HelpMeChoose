package commanderpepper.helpmechoose

import androidx.compose.ui.test.DesktopComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runDesktopComposeUiTest

/**
 * Runs a UI test in a phone-sized window (480 x 800), where the app shows one screen at a time. The
 * default test window (1024 x 768) is wide enough for two panes.
 */
@OptIn(ExperimentalTestApi::class)
fun runPhoneSizedTest(block: suspend DesktopComposeUiTest.() -> Unit) =
    runDesktopComposeUiTest(width = 480, height = 800, block = block)
