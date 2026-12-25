package commanderpepper.helpmechoose

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.MouseButton
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.test.waitUntilAtLeastOneExists
import androidx.compose.ui.test.waitUntilExactlyOneExists
import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import commanderpepper.helpmechoose.data.di.DataModule
import commanderpepper.helpmechoose.domain.di.DomainModule
import commanderpepper.helpmechoose.data.local.HMCListDatabase
import commanderpepper.helpmechoose.ui.App
import commanderpepper.helpmechoose.ui.module.HMCUIModule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.IO
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module

/** The top bar's back and close icons, and the mouse's back button on desktop. Uses an in-memory database. */
@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
class DesktopNavigationTest {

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
    }

    @After
    fun tearDown() {
        stopKoin()
        database.close()
        Dispatchers.resetMain()
    }

    @Test
    fun topBarIconsGoBackOneScreen() = runComposeUiTest {
        setContent { App() }

        // Home is the top level: no icon
        waitUntilExactlyOneExists(hasText("Add a list!"))
        assertNoNavigationIcon()

        // New List gets a close icon, which leaves without saving
        onNodeWithText("New List").performClick()
        waitUntilExactlyOneExists(hasContentDescription("Close"))
        onNodeWithContentDescription("Back").assertDoesNotExist()
        onNodeWithContentDescription("Close").performClick()
        waitUntilExactlyOneExists(hasText("Add a list!"))
        assertNoNavigationIcon()

        createDrinksList()

        // Detail gets a back arrow
        onNodeWithText("Drinks").performClick()
        waitUntilExactlyOneExists(hasText("Sort Drinks"))
        onNodeWithContentDescription("Close").assertDoesNotExist()
        onNodeWithContentDescription("Back").performClick()
        waitUntilExactlyOneExists(hasContentDescription("Expand Drinks"))
        assertNoNavigationIcon()

        // Sort gets a close icon and returns to wherever it was opened from: home...
        onNodeWithContentDescription("Expand Drinks").performClick()
        onNodeWithText("Sort").performClick()
        waitUntilExactlyOneExists(hasText("Which do you like better?"))
        onNodeWithContentDescription("Close").performClick()
        // The card is still expanded on the way back
        waitUntilExactlyOneExists(hasContentDescription("Collapse Drinks"))
        assertNoNavigationIcon()

        // ...or the detail screen
        onNodeWithText("Drinks").performClick()
        waitUntilExactlyOneExists(hasText("Sort Drinks"))
        onNodeWithText("Sort Drinks").performClick()
        waitUntilExactlyOneExists(hasText("Which do you like better?"))
        onNodeWithContentDescription("Close").performClick()
        waitUntilExactlyOneExists(hasText("Sort Drinks"))
        onNodeWithContentDescription("Back").assertExists()
    }

    @Test
    fun mouseBackButtonGoesBackOneScreen() = runComposeUiTest {
        val backShortcuts = DesktopBackShortcuts()
        setContent { backShortcuts.Content { App() } }

        waitUntilExactlyOneExists(hasText("Add a list!"))
        createDrinksList()

        onNodeWithText("Drinks").performClick()
        waitUntilExactlyOneExists(hasText("Sort Drinks"))
        onNodeWithText("Sort Drinks").performClick()
        waitUntilExactlyOneExists(hasText("Which do you like better?"))

        // Sort -> detail -> home, one screen per press
        pressMouseBack()
        waitUntilExactlyOneExists(hasText("Sort Drinks"))
        pressMouseBack()
        waitUntilExactlyOneExists(hasContentDescription("Expand Drinks"))

        // Nothing to go back to on home: stays put without crashing
        pressMouseBack()
        waitForIdle()
        onNodeWithContentDescription("Expand Drinks").assertExists()
    }

    private fun ComposeUiTest.createDrinksList() {
        onNodeWithText("New List").performClick()
        waitUntilAtLeastOneExists(hasSetTextAction())
        val fields = onAllNodes(hasSetTextAction())
        fields[0].performTextInput("Drinks")
        listOf("Tea", "Coffee").forEach { item ->
            fields[1].performTextInput(item)
            onNodeWithContentDescription("Add Item").performClick()
        }
        onNodeWithText("Save your new list").performClick()
        waitUntilExactlyOneExists(hasText("Drinks"))
    }

    private fun ComposeUiTest.assertNoNavigationIcon() {
        onNodeWithContentDescription("Back").assertDoesNotExist()
        onNodeWithContentDescription("Close").assertDoesNotExist()
    }

    // MouseButton(3) is what desktop reports for the mouse's back side button (AWT button 4)
    private fun ComposeUiTest.pressMouseBack() {
        onRoot().performMouseInput {
            press(MouseButton(3))
            release(MouseButton(3))
        }
    }
}
