package commanderpepper.helpmechoose.ui.detail

import androidx.lifecycle.SavedStateHandle
import commanderpepper.helpmechoose.database.model.HMCLists
import commanderpepper.helpmechoose.database.model.HMCListsValues
import commanderpepper.helpmechoose.database.model.Relation
import commanderpepper.helpmechoose.ui.FakeHMCListDataSource
import commanderpepper.helpmechoose.ui.MainDispatcherRule
import commanderpepper.helpmechoose.ui.R
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * Covers the scoring: each pair gives +1 to the preferred item and -1 to the other.
 * Robolectric because the ViewModel reads its route with SavedStateHandle.toRoute(), which uses Bundle.
 */
@RunWith(RobolectricTestRunner::class)
class HMCDetailViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val dataSource = FakeHMCListDataSource()

    private fun viewModelFor(listId: String) = HMCDetailViewModel(
        savedStateHandle = SavedStateHandle(mapOf("listId" to listId)),
        hmcListDataSource = dataSource
    )

    private suspend fun saveList(vararg values: Triple<String, String, Relation>) {
        dataSource.saveHMCList(HMCLists(id = LIST_ID, name = "Snacks"))
        values.forEach { (keyOne, keyTwo, relation) ->
            dataSource.insertValue(HMCListsValues(id = LIST_ID, key1 = keyOne, key2 = keyTwo, relation = relation))
        }
    }

    private suspend fun HMCDetailViewModel.successState(): HMCDetailListUI =
        (hmcDetailUIState.first { it is HMCDetailUIState.Success } as HMCDetailUIState.Success).hmcDetailList

    @Test
    fun `GREATER and LESS move points and items are ranked by score`() = runTest {
        saveList(
            Triple("Chips", "Cookies", Relation.GREATER),   // Chips +1, Cookies -1
            Triple("Chips", "Pretzels", Relation.GREATER),  // Chips +1, Pretzels -1
            Triple("Cookies", "Pretzels", Relation.LESS)    // Pretzels +1, Cookies -1
        )

        val result = viewModelFor(LIST_ID).successState()

        assertEquals("Snacks", result.name)
        assertEquals(
            listOf("Chips" to 2, "Pretzels" to 0, "Cookies" to -2),
            result.items.map { it.itemName to it.value }
        )
    }

    @Test
    fun `EQUAL leaves both items at zero`() = runTest {
        saveList(Triple("Chips", "Cookies", Relation.EQUAL))

        val result = viewModelFor(LIST_ID).successState()

        assertTrue(result.items.all { it.value == 0 })
        assertEquals(setOf("Chips", "Cookies"), result.items.map { it.itemName }.toSet())
    }

    @Test
    fun `top three get gold, silver and bronze trophies, the rest get none`() = runTest {
        saveList(
            Triple("A", "B", Relation.GREATER),
            Triple("A", "C", Relation.GREATER),
            Triple("A", "D", Relation.GREATER),
            Triple("B", "C", Relation.GREATER),
            Triple("B", "D", Relation.GREATER),
            Triple("C", "D", Relation.GREATER)
        )

        val items = viewModelFor(LIST_ID).successState().items

        assertEquals(listOf("A", "B", "C", "D"), items.map { it.itemName })
        assertEquals(
            listOf(R.color.gold_trophy, R.color.silver_trophy, R.color.bronze_trophy),
            items.take(3).map { it.trophyColor }
        )
        assertEquals(listOf(24, 20, 16), items.take(3).map { it.textSize })
        assertNull(items[3].itemTrophy)
        assertNull(items[3].trophyColor)
        assertEquals(12, items[3].textSize)
    }

    @Test
    fun `a list with no values shows Error`() = runTest {
        dataSource.saveHMCList(HMCLists(id = LIST_ID, name = "Empty"))

        val state = viewModelFor(LIST_ID).hmcDetailUIState.first { it !is HMCDetailUIState.Loading }

        assertEquals(HMCDetailUIState.Error, state)
    }

    @Test
    fun `an unknown list shows Error`() = runTest {
        val state = viewModelFor("missing").hmcDetailUIState.first { it !is HMCDetailUIState.Loading }

        assertEquals(HMCDetailUIState.Error, state)
    }

    private companion object {
        const val LIST_ID = "list-1"
    }
}
