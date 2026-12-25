package commanderpepper.helpmechoose

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.test.waitUntilDoesNotExist
import androidx.compose.ui.test.waitUntilExactlyOneExists
import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import commanderpepper.helpmechoose.data.local.HMCLists
import commanderpepper.helpmechoose.data.local.HMCListsValues
import commanderpepper.helpmechoose.data.local.Relation
import commanderpepper.helpmechoose.data.di.DataModule
import commanderpepper.helpmechoose.domain.di.DomainModule
import commanderpepper.helpmechoose.data.local.HMCListDatabase
import commanderpepper.helpmechoose.ui.App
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

/** The home screen's list cards: expanding, the top three items, and deleting. Uses an in-memory database. */
@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
class HomeListCardTest {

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
        // Drinks, sorted: Juice 3, Coffee 1, Tea -1, Water -3
        runBlocking {
            val dao = database.hmcDao()
            dao.insertList(HMCLists("1", "Drinks"))
            listOf(
                HMCListsValues("1", "Coffee", "Juice", Relation.LESS),
                HMCListsValues("1", "Coffee", "Tea", Relation.GREATER),
                HMCListsValues("1", "Coffee", "Water", Relation.GREATER),
                HMCListsValues("1", "Juice", "Tea", Relation.GREATER),
                HMCListsValues("1", "Juice", "Water", Relation.GREATER),
                HMCListsValues("1", "Tea", "Water", Relation.GREATER)
            ).forEach { dao.insertValue(it) }
        }
    }

    @After
    fun tearDown() {
        stopKoin()
        database.close()
        Dispatchers.resetMain()
    }

    @Test
    fun expandShowsTopThreeAndCollapseHidesThem() = runComposeUiTest {
        setContent { App() }

        // Collapsed: just the name and the expand button
        waitUntilExactlyOneExists(hasContentDescription("Expand Drinks"))
        onNodeWithText("Juice").assertDoesNotExist()
        onNodeWithText("Sort").assertDoesNotExist()

        onNodeWithContentDescription("Expand Drinks").performClick()
        waitUntilExactlyOneExists(hasContentDescription("Collapse Drinks"))
        // Top three only, each with its trophy; Water (fourth) isn't shown
        onNodeWithText("Juice").assertExists()
        onNodeWithText("3 pts").assertExists()
        onNodeWithText("Coffee").assertExists()
        onNodeWithText("1 pt").assertExists()
        onNodeWithText("Tea").assertExists()
        // Plural rules use the absolute value, so -1 is singular
        onNodeWithText("-1 pt").assertExists()
        onNodeWithText("Water").assertDoesNotExist()
        onNodeWithContentDescription("Gold trophy").assertExists()
        onNodeWithContentDescription("Silver trophy").assertExists()
        onNodeWithContentDescription("Bronze trophy").assertExists()
        onNodeWithText("Delete").assertExists()
        onNodeWithText("Sort").assertExists()

        onNodeWithContentDescription("Collapse Drinks").performClick()
        waitUntilDoesNotExist(hasText("Juice"))
        onNodeWithContentDescription("Expand Drinks").assertExists()
    }

    @Test
    fun deleteAsksFirstAndCancelKeepsTheList() = runComposeUiTest {
        setContent { App() }

        waitUntilExactlyOneExists(hasContentDescription("Expand Drinks"))
        onNodeWithContentDescription("Expand Drinks").performClick()

        // Cancel keeps the list
        onNodeWithText("Delete").performClick()
        waitUntilExactlyOneExists(hasText("Do you really want to delete Drinks?"))
        onNodeWithText("Cancel").performClick()
        waitUntilDoesNotExist(hasText("Do you really want to delete Drinks?"))
        onNodeWithText("Drinks").assertExists()

        // Confirming deletes it: the card's Delete, then the dialog's
        onNodeWithText("Delete").performClick()
        waitUntilExactlyOneExists(hasText("Do you really want to delete Drinks?"))
        onAllNodes(hasText("Delete"))[1].performClick()
        waitUntilExactlyOneExists(hasText("Add a list!"))
    }

    @Test
    fun tappingTheCardOpensTheList() = runComposeUiTest {
        setContent { App() }

        waitUntilExactlyOneExists(hasText("Drinks"))
        onNodeWithText("Drinks").performClick()
        waitUntilExactlyOneExists(hasText("Sort Drinks"))
    }
}
