package commanderpepper.helpmechoose

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.test.waitUntilAtLeastOneExists
import androidx.compose.ui.test.waitUntilExactlyOneExists
import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import commanderpepper.helpmechoose.database.module.HMCDatabaseModule
import commanderpepper.helpmechoose.domain.di.DomainModule
import commanderpepper.helpmechoose.database.room.HMCListDatabase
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
            modules(HMCUIModule, DomainModule, HMCDatabaseModule, module { single<HMCListDatabase> { db } })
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

            // First field is the list name, second is the item field with the + icon
            waitUntilAtLeastOneExists(hasSetTextAction())
            val fields = onAllNodes(hasSetTextAction())
            fields[0].performTextInput("Drinks")
            listOf("Tea", "Coffee", "Juice").forEach { item ->
                fields[1].performTextInput(item)
                onNodeWithContentDescription("Add Item").performClick()
            }
            onNodeWithText("Save your new list").performClick()

            // Back on home: open the list's detail screen, then sort it
            waitUntilExactlyOneExists(hasText("Drinks"))
            onNodeWithText("Drinks").performClick()
            waitUntilExactlyOneExists(hasText("Sort Drinks"))
            onNodeWithText("Sort Drinks").performClick()

            // Pairs come in key order (Coffee/Juice, Tea/Coffee, Tea/Juice). Prefer Juice over Coffee,
            // Coffee over Tea and Juice over Tea, giving Juice 2, Coffee 0, Tea -2
            waitUntilExactlyOneExists(hasText("Which do you like better?"))
            repeat(3) {
                val pair = listOf("Coffee", "Juice", "Tea").filter { name ->
                    onAllNodesWithText(name).fetchSemanticsNodes().isNotEmpty()
                }
                val pick = when (pair) {
                    listOf("Coffee", "Juice") -> "Juice"
                    listOf("Coffee", "Tea") -> "Coffee"
                    else -> "Juice"
                }
                onNodeWithText(pick).performClick()
                waitForIdle()
            }

            waitUntilExactlyOneExists(hasText("Juice\t\tpts: 2"))
            onNodeWithText("Coffee\t\tpts: 0").assertExists()
            onNodeWithText("Tea\t\tpts: -2").assertExists()
        }
        stopApp()

        // "Restart": a fresh Koin graph and database instance on the same file
        startApp()
        runComposeUiTest {
            setContent { App() }
            waitUntilExactlyOneExists(hasText("Drinks"))
            onNodeWithText("Drinks").performClick()
            waitUntilExactlyOneExists(hasText("Juice\t\tpts: 2"))
            onNodeWithText("Coffee\t\tpts: 0").assertExists()
            onNodeWithText("Tea\t\tpts: -2").assertExists()
        }
    }
}
