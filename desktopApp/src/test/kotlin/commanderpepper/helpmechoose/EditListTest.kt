package commanderpepper.helpmechoose

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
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
import commanderpepper.helpmechoose.ui.module.HMCUIModule
import commanderpepper.helpmechoose.ui.newlist.NewListTags
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module

/** Editing a list from Detail's pencil and from its Home card. Uses an in-memory database. */
@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
class EditListTest {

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
        // Drinks, fully sorted: Juice beat Coffee and Tea, Coffee beat Tea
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
    }

    @After
    fun tearDown() {
        stopKoin()
        database.close()
        Dispatchers.resetMain()
    }

    private fun storedPairs() = runBlocking { database.hmcDao().getHMCListsValues("1").first() }

    private fun storedName() = runBlocking { database.hmcDao().getHMCListById("1").first()?.name }

    private fun ComposeUiTest.item(text: String) = onNode(hasText(text) and hasSetTextAction())

    private fun ComposeUiTest.openDetail() {
        waitUntilExactlyOneExists(hasText("Drinks"))
        onNodeWithText("Drinks").performClick()
        waitUntilExactlyOneExists(hasText("Sort Drinks"))
    }

    private fun ComposeUiTest.tapEditOnHome() {
        waitUntilExactlyOneExists(hasContentDescription("Expand Drinks"))
        onNodeWithContentDescription("Expand Drinks").performClick()
        onNodeWithText("Edit").performClick()
    }

    private fun ComposeUiTest.waitForForm() {
        waitUntilExactlyOneExists(hasText("Edit list"))
        waitUntilExactlyOneExists(hasText("Coffee") and hasSetTextAction())
    }

    private fun ComposeUiTest.tapSave() = onNode(hasText("Save") and hasClickAction()).performClick()

    @Test
    fun editingFromDetailRenamesRemovesAndAddsItems() = runPhoneSizedTest {
        setContent { App() }
        openDetail()

        onNodeWithContentDescription("Edit list").performClick()
        waitForForm()
        // Nothing changed yet
        onNode(hasText("Save") and hasClickAction()).assertIsNotEnabled()

        item("Coffee").performTextReplacement("Espresso")
        onNodeWithContentDescription("Remove Tea").performClick()
        onNodeWithTag(NewListTags.ADD_ITEM).performTextInput("Water")
        onNodeWithTag(NewListTags.ADD_ITEM).performImeAction()
        tapSave()

        // Back on the same Detail, with the new items
        waitUntilExactlyOneExists(hasText("Sort Drinks"))
        waitUntilExactlyOneExists(hasText("Espresso"))
        onNodeWithText("Water").assertExists()
        onNodeWithText("Tea").assertDoesNotExist()
        onNode(hasTestTag(NewListTags.NAME)).assertDoesNotExist()
        assertEquals(
            listOf(
                HMCListsValues("1", "Espresso", "Juice", Relation.LESS),
                HMCListsValues("1", "Espresso", "Water", Relation.UNANSWERED),
                HMCListsValues("1", "Juice", "Water", Relation.UNANSWERED)
            ),
            storedPairs()
        )

        // The new pairs are left to sort: Continue asks only them
        onNodeWithText("Sort Drinks").performClick()
        waitUntilExactlyOneExists(hasText("You’ve answered 1 of 3 pairs."))
        onNodeWithText("Continue sorting").performClick()
        waitUntilExactlyOneExists(hasText("2 pairs left"))
        onNode(hasText("Water") and hasClickAction()).assertExists()
    }

    @Test
    fun editingFromTheHomeCardSavesAndOpensTheList() = runPhoneSizedTest {
        setContent { App() }

        tapEditOnHome()
        waitForForm()
        onNodeWithTag(NewListTags.NAME).performTextReplacement("Hot drinks")
        tapSave()

        waitUntilExactlyOneExists(hasText("Sort Hot drinks"))
        assertEquals("Hot drinks", storedName())
        // Renaming the list keeps every answer
        assertEquals(3, storedPairs().count { it.relation != Relation.UNANSWERED })

        // Edit List was replaced by Detail, so Back goes home
        onNodeWithContentDescription("Back").performClick()
        // The card stays expanded from tapping Edit
        waitUntilExactlyOneExists(hasContentDescription("Collapse Hot drinks"))
    }

    @Test
    fun closingThrowsTheChangesAway() = runPhoneSizedTest {
        setContent { App() }

        tapEditOnHome()
        waitForForm()
        onNodeWithTag(NewListTags.NAME).performTextReplacement("Hot drinks")
        onNodeWithContentDescription("Remove Tea").performClick()
        onNodeWithContentDescription("Close").performClick()

        waitUntilDoesNotExist(hasText("Edit list"))
        waitUntilExactlyOneExists(hasContentDescription("Collapse Drinks"))
        assertEquals("Drinks", storedName())
        assertEquals(3, storedPairs().size)
    }
}
