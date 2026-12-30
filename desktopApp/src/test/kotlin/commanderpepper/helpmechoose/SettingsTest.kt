package commanderpepper.helpmechoose

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.Clipboard
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.MouseButton
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isOff
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.test.waitUntilDoesNotExist
import androidx.compose.ui.test.waitUntilExactlyOneExists
import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import commanderpepper.helpmechoose.data.local.HMCListDatabase
import commanderpepper.helpmechoose.data.local.HMCLists
import commanderpepper.helpmechoose.data.local.HMCListsValues
import commanderpepper.helpmechoose.data.local.Relation
import commanderpepper.helpmechoose.ui.App
import commanderpepper.helpmechoose.ui.AppTags
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.IO
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.koin.core.context.stopKoin
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.Transferable

/**
 * Settings: opened from Home's gear, full screen on a narrow window and beside Home on a wide one.
 * Uses an in-memory database and a temporary settings file.
 */
@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
class SettingsTest {

    /** Keeps what's copied, so tests don't touch the real clipboard. */
    @OptIn(ExperimentalComposeUiApi::class)
    private class FakeClipboard : Clipboard {
        private var entry: ClipEntry? = null

        override suspend fun getClipEntry(): ClipEntry? = entry

        override suspend fun setClipEntry(clipEntry: ClipEntry?) {
            entry = clipEntry
        }

        val text: String?
            get() = (entry?.nativeClipEntry as? Transferable)?.getTransferData(DataFlavor.stringFlavor) as? String
    }

    /** Keeps the links opened, so tests don't open a browser. */
    private class FakeUriHandler : UriHandler {
        val opened = mutableListOf<String>()
        override fun openUri(uri: String) {
            opened += uri
        }
    }

    private lateinit var database: HMCListDatabase
    private val clipboard = FakeClipboard()
    private val uriHandler = FakeUriHandler()

    @Before
    fun setUp() {
        // See DesktopAppFlowTest: test input arrives on the test thread, so make that the main one
        Dispatchers.setMain(UnconfinedTestDispatcher())
        database = Room.inMemoryDatabaseBuilder<HMCListDatabase>()
            .setDriver(BundledSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.IO)
            .build()
        runBlocking {
            database.hmcDao().insertListWithValues(
                HMCLists("1", "Drinks"),
                listOf(
                    HMCListsValues("1", "Coffee", "Juice", Relation.LESS),
                    HMCListsValues("1", "Coffee", "Tea", Relation.GREATER),
                    HMCListsValues("1", "Juice", "Tea", Relation.GREATER)
                )
            )
        }
        startTestKoin(database)
    }

    @After
    fun tearDown() {
        stopKoin()
        database.close()
        Dispatchers.resetMain()
    }

    private val gear = hasContentDescription("Settings") and isToggleable()
    private val numberItems = hasText("Number items when copying") and isToggleable()
    private val inHomePane = hasAnyAncestor(hasTestTag(AppTags.HOME_PANE))
    private fun card(name: String): SemanticsMatcher = hasText(name) and inHomePane

    private val backShortcuts = DesktopBackShortcuts()

    private fun ComposeUiTest.showApp(twoPanes: () -> Boolean? = { null }) = setContent {
        CompositionLocalProvider(LocalClipboard provides clipboard, LocalUriHandler provides uriHandler) {
            backShortcuts.Content { App(twoPanes = twoPanes()) }
        }
    }

    private fun ComposeUiTest.openSettings() {
        waitUntilExactlyOneExists(gear)
        onNode(gear).performClick()
        waitUntilExactlyOneExists(numberItems)
    }

    private fun ComposeUiTest.pressMouseBack() {
        onRoot().performMouseInput {
            press(MouseButton(3))
            release(MouseButton(3))
        }
    }

    private fun runWideTest(block: suspend ComposeUiTest.() -> Unit) =
        runDesktopComposeUiTest(width = 1280, height = 800, block = block)

    @Test
    fun theGearOpensSettingsWithOptionsAndAbout() = runPhoneSizedTest {
        showApp()
        openSettings()

        onNodeWithText("Options").assertExists()
        onNodeWithText("About").assertExists()
        onNode(numberItems).assertIsOn()
        onNode(hasText("Version ", substring = true)).assertExists()
        onNodeWithText("Your lists are stored only on this device, and nothing is shared.").assertExists()

        onNode(hasText("Source code") and hasClickAction()).performClick()
        assertEquals(listOf("https://github.com/commanderpepper/HelpMeChoose"), uriHandler.opened)

        // A screen you move to, so it has a back arrow to Home
        onNodeWithContentDescription("Back").performClick()
        waitUntilDoesNotExist(numberItems)
        onNodeWithText("Drinks").assertExists()
    }

    @Test
    fun turningNumberingOffCopiesPlainNames() = runPhoneSizedTest {
        showApp()
        openSettings()
        onNode(numberItems).performClick()
        // The switch shows what's saved, so it turns off once the settings file is written
        waitUntilExactlyOneExists(numberItems and isOff())
        onNodeWithContentDescription("Back").performClick()

        waitUntilExactlyOneExists(hasText("Drinks"))
        onNodeWithText("Drinks").performClick()
        waitUntilExactlyOneExists(hasText("Sort Drinks"))
        onNodeWithContentDescription("Copy list").performClick()
        waitUntilExactlyOneExists(hasText("Copied to clipboard"))
        assertEquals("Drinks\nJuice\nCoffee\nTea", clipboard.text)

        // And it's still off the next time Settings opens
        onNodeWithContentDescription("Back").performClick()
        openSettings()
        onNode(numberItems).assertIsOff()
    }

    @Test
    fun onAWideWindowSettingsOpensBesideHome() = runWideTest {
        showApp()
        openSettings()

        // Home stays on the left, Settings takes the placeholder's place, with no back arrow
        onNode(card("Drinks")).assertExists()
        onNodeWithTag(AppTags.PLACEHOLDER).assertDoesNotExist()
        onNodeWithContentDescription("Back").assertDoesNotExist()
        onNode(gear).assertIsOn()

        // Tapping it again leaves Settings open
        onNode(gear).performClick()
        onNode(numberItems).assertExists()

        // A list replaces it rather than piling up behind it
        onNode(card("Drinks")).performClick()
        waitUntilExactlyOneExists(hasText("Sort Drinks") and hasClickAction())
        onNode(numberItems).assertDoesNotExist()
        onNode(gear).assertIsOff()

        // And Settings replaces the list, so one Back goes straight to the placeholder
        openSettings()
        onNodeWithText("Sort Drinks").assertDoesNotExist()
        pressMouseBack()
        waitUntilExactlyOneExists(hasTestTag(AppTags.PLACEHOLDER))
        onNode(numberItems).assertDoesNotExist()
    }

    @Test
    fun resizingKeepsSettingsOpen() = runDesktopComposeUiTest(width = 1280, height = 800) {
        var wide by mutableStateOf(false)
        showApp { wide }
        openSettings()
        onNodeWithContentDescription("Back").assertExists()

        wide = true
        waitUntilExactlyOneExists(hasTestTag(AppTags.HOME_PANE))
        onNode(numberItems).assertExists()
        onNodeWithContentDescription("Back").assertDoesNotExist()
        onNode(gear).assertIsOn()

        wide = false
        waitUntilDoesNotExist(hasTestTag(AppTags.HOME_PANE))
        onNode(numberItems).assertExists()
        onNodeWithContentDescription("Back").assertExists()
    }
}
