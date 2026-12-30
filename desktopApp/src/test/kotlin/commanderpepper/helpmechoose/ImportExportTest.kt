package commanderpepper.helpmechoose

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.Clipboard
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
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
import commanderpepper.helpmechoose.ui.newlist.IMPORT_TEXT_TAG
import commanderpepper.helpmechoose.ui.newlist.NewListTags
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.Transferable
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
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module

/** Importing items on New List, and copying a list from Detail. Uses an in-memory database. */
@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
class ImportExportTest {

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

    private lateinit var database: HMCListDatabase
    private val clipboard = FakeClipboard()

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

    private fun ComposeUiTest.showApp() = setContent {
        CompositionLocalProvider(LocalClipboard provides clipboard) { App() }
    }

    private fun ComposeUiTest.openImport() {
        waitUntilExactlyOneExists(hasContentDescription("New List"))
        onNodeWithContentDescription("New List").performClick()
        waitUntilExactlyOneExists(hasTestTag(NewListTags.NAME))
        onNodeWithText("Import").performClick()
        waitUntilExactlyOneExists(hasTestTag(IMPORT_TEXT_TAG))
    }

    private fun ComposeUiTest.tapAdd() = onNode(hasText("Add") and hasClickAction()).performClick()

    private fun ComposeUiTest.item(text: String) = onNode(hasText(text) and hasSetTextAction())

    @Test
    fun importingACommaListAddsEachItem() = runPhoneSizedTest {
        showApp()
        openImport()

        onNodeWithTag(IMPORT_TEXT_TAG).performTextInput("Juice, Coffee, Tea")
        onNodeWithText("3 items found").assertExists()
        tapAdd()

        waitUntilDoesNotExist(hasTestTag(IMPORT_TEXT_TAG))
        item("Juice").assertExists()
        item("Coffee").assertExists()
        item("Tea").assertExists()
    }

    @Test
    fun importingCopiedTextCanFillInTheName() = runPhoneSizedTest {
        showApp()
        openImport()

        onNodeWithTag(IMPORT_TEXT_TAG).performTextInput("Drinks\nJuice\nCoffee")
        onNodeWithText("3 items found").assertExists()
        onNodeWithText("Use the first line as the list name").performClick()
        onNodeWithText("2 items found").assertExists()
        tapAdd()

        waitUntilDoesNotExist(hasTestTag(IMPORT_TEXT_TAG))
        onNodeWithTag(NewListTags.NAME).assertTextContains("Drinks")
        item("Juice").assertExists()
        item("Coffee").assertExists()
        onNode(hasText("Save") and hasClickAction()).assertIsEnabled()
    }

    @Test
    fun copyingAListPutsItsNameAndRankedItemsOnTheClipboard() = runPhoneSizedTest {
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
        showApp()
        waitUntilExactlyOneExists(hasText("Drinks"))
        onNodeWithText("Drinks").performClick()
        waitUntilExactlyOneExists(hasText("Sort Drinks"))

        onNodeWithContentDescription("Copy list").performClick()

        waitUntilExactlyOneExists(hasText("Copied to clipboard"))
        assertEquals("Drinks\n1. Juice\n2. Coffee\n3. Tea", clipboard.text)
    }
}
