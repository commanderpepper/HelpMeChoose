package commanderpepper.helpmechoose

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.test.waitUntilExactlyOneExists
import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import commanderpepper.helpmechoose.data.di.DataModule
import commanderpepper.helpmechoose.data.local.HMCListDatabase
import commanderpepper.helpmechoose.domain.di.DomainModule
import commanderpepper.helpmechoose.ui.App
import commanderpepper.helpmechoose.ui.module.HMCUIModule
import commanderpepper.helpmechoose.ui.newlist.NewListTags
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

/** The New List screen: the top bar's Save, typing items with Enter, repeats and removing. */
@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
class NewListScreenTest {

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
    fun saveIsInTheTopBarAndOnlyEnabledForAValidList() = runComposeUiTest {
        setContent { App() }
        onNodeWithContentDescription("New List").performClick()

        waitUntilExactlyOneExists(hasText("New list"))
        onNodeWithText("Save").assertIsNotEnabled()
        onNodeWithText("Add at least 2 items to compare").assertIsDisplayed()

        fillNewList("Drinks", "Tea")
        onNodeWithText("Save").assertIsNotEnabled()

        // Typed in the add row but not added yet still counts
        onNodeWithTag(NewListTags.ADD_ITEM).performTextInput("Coffee")
        onNodeWithText("Save").assertIsEnabled()
        onNodeWithText("Add at least 2 items to compare").assertDoesNotExist()

        onNodeWithText("Save").performClick()
        // Saving starts sorting the new list, in place of New List: closing Sort goes home
        waitUntilExactlyOneExists(hasText("Which do you like better?"))
        onNodeWithText("New list").assertDoesNotExist()
        onNodeWithContentDescription("Close").performClick()
        waitUntilExactlyOneExists(hasContentDescription("Expand Drinks"))
    }

    @Test
    fun pressingEnterAddsTheItemAndKeepsTypingInTheAddRow() = runComposeUiTest {
        setContent { App() }
        onNodeWithContentDescription("New List").performClick()
        waitUntilExactlyOneExists(hasText("New list"))

        val addRow = onNodeWithTag(NewListTags.ADD_ITEM)
        addRow.performClick()
        addRow.performTextInput("Tea")
        addRow.performKeyInput { pressKey(Key.Enter) }

        // Tea became its own row, with a remove button; the add row is empty and still focused
        onNodeWithContentDescription("Remove Tea").assertIsDisplayed()
        addRow.assertIsFocused()
        addRow.performTextInput("Coffee")
        addRow.performKeyInput { pressKey(Key.Enter) }
        onNodeWithContentDescription("Remove Coffee").assertIsDisplayed()
    }

    @Test
    fun aRepeatedItemIsFlaggedAndNotAdded() = runComposeUiTest {
        setContent { App() }
        onNodeWithContentDescription("New List").performClick()

        fillNewList("Drinks", "Tea", "Coffee")
        onNodeWithTag(NewListTags.ADD_ITEM).performTextInput("tea")

        onNodeWithText("Already in the list").assertIsDisplayed()
        onNodeWithTag(NewListTags.ADD_ITEM).performKeyInput { pressKey(Key.Enter) }
        onNodeWithContentDescription("Remove tea").assertDoesNotExist()
        onNodeWithText("Save").assertIsNotEnabled()
    }

    @Test
    fun removingAnItemCanMakeTheListTooShort() = runComposeUiTest {
        setContent { App() }
        onNodeWithContentDescription("New List").performClick()

        fillNewList("Drinks", "Tea", "Coffee")
        onNodeWithText("Save").assertIsEnabled()

        onNodeWithContentDescription("Remove Coffee").performClick()
        onNodeWithContentDescription("Remove Coffee").assertDoesNotExist()
        onNodeWithText("Save").assertIsNotEnabled()
    }
}
