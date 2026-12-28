package commanderpepper.helpmechoose

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasClickAction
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
import commanderpepper.helpmechoose.data.di.DataModule
import commanderpepper.helpmechoose.data.local.HMCListDatabase
import commanderpepper.helpmechoose.data.local.HMCLists
import commanderpepper.helpmechoose.data.local.HMCListsValues
import commanderpepper.helpmechoose.data.local.Relation
import commanderpepper.helpmechoose.domain.di.DomainModule
import commanderpepper.helpmechoose.ui.App
import commanderpepper.helpmechoose.ui.module.HMCUIModule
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

/**
 * Tapping Sort on a list left part way through asks whether to continue or start over; other lists
 * go straight to sorting. Uses an in-memory database.
 */
@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
class SortChoiceTest {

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

    /** Drinks with its pairs answered as given; null for not answered yet. */
    private fun saveDrinks(coffeeJuice: Relation, coffeeTea: Relation, juiceTea: Relation) = runBlocking {
        val dao = database.hmcDao()
        dao.insertList(HMCLists("1", "Drinks"))
        dao.insertValue(HMCListsValues("1", "Coffee", "Juice", coffeeJuice))
        dao.insertValue(HMCListsValues("1", "Coffee", "Tea", coffeeTea))
        dao.insertValue(HMCListsValues("1", "Juice", "Tea", juiceTea))
    }

    private fun savePartlySortedDrinks() =
        saveDrinks(coffeeJuice = Relation.LESS, coffeeTea = Relation.UNANSWERED, juiceTea = Relation.UNANSWERED)

    private fun ComposeUiTest.tapSortOnHome() {
        waitUntilExactlyOneExists(hasContentDescription("Expand Drinks"))
        onNodeWithContentDescription("Expand Drinks").performClick()
        onNodeWithText("Sort").performClick()
    }

    /** Waits for Sort to ask the pair [one]/[two]: both are buttons there. */
    private fun ComposeUiTest.waitForPair(one: String, two: String) {
        waitUntilExactlyOneExists(hasText("Which do you like better?"))
        waitUntilExactlyOneExists(hasText(one) and hasClickAction())
        waitUntilExactlyOneExists(hasText(two) and hasClickAction())
    }

    private val sheetText = "You’ve answered 1 of 3 pairs."

    @Test
    fun continueAsksOnlyThePairsNotAnsweredYet() = runComposeUiTest {
        savePartlySortedDrinks()
        setContent { App() }

        tapSortOnHome()
        waitUntilExactlyOneExists(hasText(sheetText))
        onNodeWithText("Continue sorting").performClick()

        // Coffee/Juice was answered, so it starts at Coffee/Tea, and the old answer still counts
        waitForPair("Coffee", "Tea")
        onNodeWithText("Ranking so far").assertExists()
        waitUntilDoesNotExist(hasText(sheetText))
        onNode(hasText("Juice") and hasClickAction()).assertDoesNotExist()
        onNodeWithText("1 pt").assertExists()
        // Two of the three pairs are left
        onNodeWithText("2 pairs left").assertExists()
    }

    @Test
    fun startOverAsksEveryPairAndClearsTheOldAnswerOnlyOnceAnswering() = runComposeUiTest {
        savePartlySortedDrinks()
        setContent { App() }

        tapSortOnHome()
        waitUntilExactlyOneExists(hasText(sheetText))
        onNodeWithText("Start over").performClick()

        waitForPair("Coffee", "Juice")
        onNodeWithText("3 pairs left").assertExists()
        // Nothing answered yet: the old answer is still saved
        assertEquals(1, answeredPairs())

        onNode(hasText("Coffee") and hasClickAction()).performClick()
        waitForPair("Coffee", "Tea")
        onNodeWithText("2 pairs left").assertExists()
        // The old answer (Juice) was replaced by the new one (Coffee), and nothing else is answered
        assertEquals(1, answeredPairs())
        assertEquals(
            Relation.GREATER,
            runBlocking { database.hmcDao().getHMCListsValues("1").first().first().relation }
        )
    }

    @Test
    fun theDetailScreensSortButtonAsksToo() = runComposeUiTest {
        savePartlySortedDrinks()
        setContent { App() }

        waitUntilExactlyOneExists(hasText("Drinks"))
        onNodeWithText("Drinks").performClick()
        waitUntilExactlyOneExists(hasText("Sort Drinks") and hasClickAction())
        onNode(hasText("Sort Drinks") and hasClickAction()).performClick()

        waitUntilExactlyOneExists(hasText(sheetText))
        onNodeWithText("Continue sorting").performClick()
        waitForPair("Coffee", "Tea")
    }

    @Test
    fun aFullySortedListGoesStraightToSorting() = runComposeUiTest {
        saveDrinks(coffeeJuice = Relation.LESS, coffeeTea = Relation.GREATER, juiceTea = Relation.GREATER)
        setContent { App() }

        tapSortOnHome()

        waitForPair("Coffee", "Juice")
        onNodeWithText("Continue sorting").assertDoesNotExist()
    }

    @Test
    fun anUnsortedListGoesStraightToSorting() = runComposeUiTest {
        saveDrinks(coffeeJuice = Relation.UNANSWERED, coffeeTea = Relation.UNANSWERED, juiceTea = Relation.UNANSWERED)
        setContent { App() }

        tapSortOnHome()

        waitForPair("Coffee", "Juice")
        onNodeWithText("Continue sorting").assertDoesNotExist()
    }

    private fun answeredPairs(): Int = runBlocking {
        database.hmcDao().getHMCListsValues("1").first().count { it.relation != Relation.UNANSWERED }
    }
}
