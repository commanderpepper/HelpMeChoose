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
 * Finishing a sort opens the list's results, wherever the sort was started, and Back from there
 * goes home. Uses an in-memory database.
 */
@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
class FinishSortTest {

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
        // Drinks with one of its three pairs answered, so Sort asks to continue or start over
        runBlocking {
            val dao = database.hmcDao()
            dao.insertList(HMCLists("1", "Drinks"))
            dao.insertValue(HMCListsValues("1", "Coffee", "Juice", Relation.LESS))
            dao.insertValue(HMCListsValues("1", "Coffee", "Tea", Relation.UNANSWERED))
            dao.insertValue(HMCListsValues("1", "Juice", "Tea", Relation.UNANSWERED))
        }
    }

    @After
    fun tearDown() {
        stopKoin()
        database.close()
        Dispatchers.resetMain()
    }

    /** Continues the sort and answers the two pairs left, picking [winners] in turn. */
    private fun ComposeUiTest.continueAndFinish(vararg winners: String) {
        waitUntilExactlyOneExists(hasText("Continue sorting"))
        onNodeWithText("Continue sorting").performClick()
        listOf("Coffee" to "Tea", "Juice" to "Tea").zip(winners) { (one, two), winner ->
            waitUntilExactlyOneExists(hasText(one) and hasClickAction())
            waitUntilExactlyOneExists(hasText(two) and hasClickAction())
            onNode(hasText(winner) and hasClickAction()).performClick()
        }
    }

    private fun ComposeUiTest.waitForDetail() {
        waitUntilExactlyOneExists(hasText("Sort Drinks") and hasClickAction())
        waitUntilDoesNotExist(hasText("Which do you like better?"))
    }

    private fun ComposeUiTest.backGoesHome() {
        onNodeWithContentDescription("Back").performClick()
        waitUntilDoesNotExist(hasText("Sort Drinks") and hasClickAction())
        // The home card, expanded or not depending on how the sort was started
        waitUntilExactlyOneExists(hasContentDescription("Drinks", substring = true))
        onNodeWithContentDescription("Back").assertDoesNotExist()
    }

    @Test
    fun finishingASortStartedFromHomeOpensTheResults() = runComposeUiTest {
        setContent { App() }
        waitUntilExactlyOneExists(hasContentDescription("Expand Drinks"))
        onNodeWithContentDescription("Expand Drinks").performClick()
        onNodeWithText("Sort").performClick()

        continueAndFinish("Tea", "Tea")

        waitForDetail()
        backGoesHome()
    }

    @Test
    fun finishingASortStartedFromTheResultsReplacesThemRatherThanStackingAnotherCopy() = runComposeUiTest {
        setContent { App() }
        waitUntilExactlyOneExists(hasText("Drinks"))
        onNodeWithText("Drinks").performClick()
        waitUntilExactlyOneExists(hasText("Sort Drinks") and hasClickAction())
        onNode(hasText("Sort Drinks") and hasClickAction()).performClick()

        continueAndFinish("Coffee", "Juice")

        waitForDetail()
        // One Back goes home: the Detail screen the sort started from was replaced
        backGoesHome()
    }
}
