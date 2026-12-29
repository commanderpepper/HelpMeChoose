package commanderpepper.helpmechoose

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.MouseButton
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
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
import commanderpepper.helpmechoose.data.di.DataModule
import commanderpepper.helpmechoose.data.local.HMCListDatabase
import commanderpepper.helpmechoose.data.local.HMCLists
import commanderpepper.helpmechoose.data.local.HMCListsValues
import commanderpepper.helpmechoose.data.local.Relation
import commanderpepper.helpmechoose.domain.di.DomainModule
import commanderpepper.helpmechoose.ui.App
import commanderpepper.helpmechoose.ui.AppTags
import commanderpepper.helpmechoose.ui.module.HMCUIModule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.IO
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module

/**
 * On a wide window Home stays on the left and the other screens open beside it; on a narrow one the
 * app shows one screen at a time. Uses an in-memory database.
 */
@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
class TwoPaneLayoutTest {

    private lateinit var database: HMCListDatabase

    @Before
    fun setUp() {
        // See DesktopAppFlowTest: test input arrives on the test thread, so make that the main one
        Dispatchers.setMain(UnconfinedTestDispatcher())
        database = Room.inMemoryDatabaseBuilder<HMCListDatabase>()
            .setDriver(BundledSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.IO)
            .build()
        startKoin {
            modules(HMCUIModule, DomainModule, DataModule, module { single<HMCListDatabase> { database } })
        }
        // Two sorted lists
        runBlocking {
            val dao = database.hmcDao()
            dao.insertList(HMCLists("1", "Drinks"))
            dao.insertValue(HMCListsValues("1", "Coffee", "Tea", Relation.GREATER))
            dao.insertList(HMCLists("2", "Pets"))
            dao.insertValue(HMCListsValues("2", "Cat", "Dog", Relation.GREATER))
        }
    }

    @After
    fun tearDown() {
        stopKoin()
        database.close()
        Dispatchers.resetMain()
    }

    private val inHomePane = hasAnyAncestor(hasTestTag(AppTags.HOME_PANE))

    /** The list's card in Home's own pane (its name also shows as Detail's title beside it). */
    private fun card(name: String): SemanticsMatcher = hasText(name) and inHomePane

    private fun runWideTest(block: suspend ComposeUiTest.() -> Unit) =
        runDesktopComposeUiTest(width = 1280, height = 800, block = block)

    private fun ComposeUiTest.pressMouseBack() {
        onRoot().performMouseInput {
            press(MouseButton(3))
            release(MouseButton(3))
        }
    }

    @Test
    fun aWideWindowShowsHomeBesideAPlaceholder() = runWideTest {
        setContent { App() }

        waitUntilExactlyOneExists(card("Drinks"))
        onNode(card("Pets")).assertExists()
        onNodeWithTag(AppTags.PLACEHOLDER).assertExists()
        onNodeWithText("Pick a list, or make a new one").assertExists()
    }

    @Test
    fun aNarrowWindowShowsOneScreenAtATime() = runPhoneSizedTest {
        setContent { App() }

        waitUntilExactlyOneExists(hasText("Drinks"))
        onNodeWithTag(AppTags.HOME_PANE).assertDoesNotExist()
        onNodeWithTag(AppTags.PLACEHOLDER).assertDoesNotExist()
    }

    @Test
    fun listsOpenBesideHomeAndReplaceEachOther() = runWideTest {
        val backShortcuts = DesktopBackShortcuts()
        setContent { backShortcuts.Content { App() } }

        waitUntilExactlyOneExists(card("Drinks"))
        onNode(card("Drinks")).performClick()
        waitUntilExactlyOneExists(hasText("Sort Drinks") and hasClickAction())
        // Home is still there, and Detail needs no back arrow beside it
        onNode(card("Pets")).assertExists()
        onNodeWithTag(AppTags.PLACEHOLDER).assertDoesNotExist()
        onNodeWithContentDescription("Back").assertDoesNotExist()

        // Another list replaces it rather than piling up behind it
        onNode(card("Pets")).performClick()
        waitUntilExactlyOneExists(hasText("Sort Pets") and hasClickAction())
        onNodeWithText("Sort Drinks").assertDoesNotExist()

        // So one Back goes straight to the placeholder
        pressMouseBack()
        waitUntilExactlyOneExists(hasTestTag(AppTags.PLACEHOLDER))
        onNodeWithText("Sort Pets").assertDoesNotExist()
    }

    @Test
    fun aNewListIsMadeAndSortedBesideHome() = runWideTest {
        setContent { App() }

        waitUntilExactlyOneExists(card("Drinks"))
        onNodeWithContentDescription("New List").performClick()
        waitUntilExactlyOneExists(hasText("New list"))
        onNodeWithContentDescription("Close").assertExists()
        onNode(card("Drinks")).assertExists()

        fillNewList("Snacks", "Chips", "Popcorn")
        onNodeWithText("Save").performClick()

        // Sorting starts beside Home, which now lists Snacks too
        waitUntilExactlyOneExists(hasText("Which do you like better?"))
        waitUntilExactlyOneExists(card("Snacks"))
        onNodeWithContentDescription("Close").assertExists()

        onNode(hasText("Chips") and hasClickAction() and !inHomePane).performClick()

        // Finishing shows the results in the same place
        waitUntilExactlyOneExists(hasText("Sort Snacks") and hasClickAction())
        waitUntilDoesNotExist(hasText("Which do you like better?"))
        onNode(card("Drinks")).assertExists()
    }

    @Test
    fun resizingKeepsTheOpenList() = runDesktopComposeUiTest(width = 1280, height = 800) {
        var wide by mutableStateOf(false)
        setContent { App(twoPanes = wide) }

        waitUntilExactlyOneExists(hasText("Drinks"))
        onNodeWithText("Drinks").performClick()
        waitUntilExactlyOneExists(hasText("Sort Drinks") and hasClickAction())
        onNodeWithContentDescription("Back").assertExists()

        // Widen: Home appears beside the same list
        wide = true
        waitUntilExactlyOneExists(card("Pets"))
        onNode(hasText("Sort Drinks") and hasClickAction()).assertExists()
        onNodeWithContentDescription("Back").assertDoesNotExist()

        // Narrow again: back to just the list, with its back arrow, which goes home
        wide = false
        waitUntilDoesNotExist(hasTestTag(AppTags.HOME_PANE))
        onNode(hasText("Sort Drinks") and hasClickAction()).assertExists()
        onNodeWithContentDescription("Back").performClick()
        waitUntilExactlyOneExists(hasContentDescription("Expand Drinks"))
    }
}
