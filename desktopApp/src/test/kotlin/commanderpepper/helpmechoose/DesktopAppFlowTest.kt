package commanderpepper.helpmechoose

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.test.waitUntilExactlyOneExists
import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import commanderpepper.helpmechoose.data.di.DataModule
import commanderpepper.helpmechoose.domain.di.DomainModule
import commanderpepper.helpmechoose.data.local.HMCListDatabase
import commanderpepper.helpmechoose.ui.App
import commanderpepper.helpmechoose.ui.detail.PodiumTags
import commanderpepper.helpmechoose.ui.module.HMCUIModule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.IO
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import java.io.File

/**
 * Drives the shared App() on desktop with the real Koin modules and Room,
 * using a database file in a temporary folder instead of the user's app-data folder.
 */
@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
class DesktopAppFlowTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var databaseFile: File
    private var database: HMCListDatabase? = null

    @Before
    fun setUp() {
        // On desktop, Lifecycle treats "main thread" as wherever Dispatchers.Main runs (the Swing
        // thread in the real app). Test input arrives on the test thread, so make that the main one.
        Dispatchers.setMain(UnconfinedTestDispatcher())
        databaseFile = File(tempFolder.root, "database.db")
    }

    @After
    fun tearDown() {
        stopApp()
        Dispatchers.resetMain()
    }

    private fun startApp() {
        val db = Room.databaseBuilder<HMCListDatabase>(name = databaseFile.absolutePath)
            .setDriver(BundledSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.IO)
            .build()
        database = db
        startKoin {
            // The last module wins, so the test database replaces the app-data one
            modules(HMCUIModule, DomainModule, DataModule, module { single<HMCListDatabase> { db } })
        }
    }

    private fun stopApp() {
        stopKoin()
        database?.close()
        database = null
    }

    @Test
    fun createSortAndReopen() {
        startApp()
        runComposeUiTest {
            setContent { App() }

            waitUntilExactlyOneExists(hasText("Add a list!"))
            onNodeWithText("New List").performClick()

            fillNewList("Drinks", "Tea", "Coffee", "Juice")
            onNodeWithText("Save").performClick()

            // Back on home: open the list's detail screen, then sort it
            waitUntilExactlyOneExists(hasText("Drinks"))
            onNodeWithText("Drinks").performClick()
            waitUntilExactlyOneExists(hasText("Sort Drinks"))
            onNodeWithText("Sort Drinks").performClick()

            // Pairs come in key order (Coffee/Juice, Tea/Coffee, Tea/Juice). Prefer Juice over Coffee,
            // Coffee over Tea and Juice over Tea, giving Juice 2, Coffee 0, Tea -2
            waitUntilExactlyOneExists(hasText("Which do you like better?"))
            // Every name is also in the live ranking below, so only the buttons (clickable) show the pair
            fun button(name: String) = hasText(name) and hasClickAction()
            repeat(3) {
                val pair = listOf("Coffee", "Juice", "Tea").filter { name ->
                    onAllNodes(button(name)).fetchSemanticsNodes().isNotEmpty()
                }
                val pick = when (pair) {
                    listOf("Coffee", "Juice") -> "Juice"
                    listOf("Coffee", "Tea") -> "Coffee"
                    else -> "Juice"
                }
                onNode(button(pick)).performClick()
                waitForIdle()
                if (it == 0) {
                    // The live ranking moved: Juice won its first pair
                    onNodeWithText("Ranking so far").assertExists()
                    onNodeWithText("1 pt").assertExists()
                }
            }

            assertDrinksPodium()
        }
        stopApp()

        // "Restart": a fresh Koin graph and database instance on the same file
        startApp()
        runComposeUiTest {
            setContent { App() }
            waitUntilExactlyOneExists(hasText("Drinks"))
            onNodeWithText("Drinks").performClick()
            assertDrinksPodium()
        }
    }

    // Juice 2, Coffee 0, Tea -2: one item on each podium step
    private fun ComposeUiTest.assertDrinksPodium() {
        waitUntilExactlyOneExists(hasTestTag(PodiumTags.step(1)) and hasText("Juice"))
        onNode(hasTestTag(PodiumTags.step(2)) and hasText("Coffee")).assertExists()
        onNode(hasTestTag(PodiumTags.step(3)) and hasText("Tea")).assertExists()
    }
}
