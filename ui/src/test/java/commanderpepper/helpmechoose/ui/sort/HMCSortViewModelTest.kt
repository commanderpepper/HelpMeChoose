package commanderpepper.helpmechoose.ui.sort

import androidx.lifecycle.SavedStateHandle
import commanderpepper.helpmechoose.database.model.HMCLists
import commanderpepper.helpmechoose.database.model.HMCListsValues
import commanderpepper.helpmechoose.database.model.Relation
import commanderpepper.helpmechoose.ui.FakeHMCListDataSource
import commanderpepper.helpmechoose.ui.MainDispatcherRule
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Robolectric because the ViewModel reads its route with SavedStateHandle.toRoute(), which uses Bundle. */
@RunWith(RobolectricTestRunner::class)
class HMCSortViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val dataSource = FakeHMCListDataSource()

    private suspend fun createList(vararg items: String) {
        dataSource.saveHMCList(HMCLists(id = LIST_ID, name = "Snacks"))
        for (i in items.indices) for (j in i + 1 until items.size) {
            dataSource.insertValue(HMCListsValues(id = LIST_ID, key1 = items[i], key2 = items[j], relation = Relation.EQUAL))
        }
    }

    private fun viewModel() = HMCSortViewModel(
        savedStateHandle = SavedStateHandle(mapOf("listId" to LIST_ID)),
        hmcListDataSource = dataSource
    )

    private fun pair(keyOne: String, keyTwo: String) =
        HMCSortUIState.Success(HMCSortUI(listId = LIST_ID, keyOne = keyOne, keyTwo = keyTwo))

    @Test
    fun `each pair is shown once, in order, then sorting is done`() = runTest {
        createList("Chips", "Cookies", "Pretzels")
        val viewModel = viewModel()

        viewModel.hmcSortUIState.first { it == pair("Chips", "Cookies") }
        viewModel.setRelationship("Chips", "Cookies", Relation.GREATER)

        viewModel.hmcSortUIState.first { it == pair("Chips", "Pretzels") }
        viewModel.setRelationship("Chips", "Pretzels", Relation.GREATER)

        viewModel.hmcSortUIState.first { it == pair("Cookies", "Pretzels") }
        viewModel.setRelationship("Cookies", "Pretzels", Relation.LESS)

        viewModel.hmcSortUIState.first { it == HMCSortUIState.DoneSorting }
    }

    @Test
    fun `answers are saved to the data source`() = runTest {
        createList("Chips", "Cookies")
        val viewModel = viewModel()
        viewModel.hmcSortUIState.first { it == pair("Chips", "Cookies") }

        viewModel.setRelationship("Chips", "Cookies", Relation.LESS)
        viewModel.hmcSortUIState.first { it == HMCSortUIState.DoneSorting }

        assertEquals(
            listOf(HMCListsValues(id = LIST_ID, key1 = "Chips", key2 = "Cookies", relation = Relation.LESS)),
            dataSource.storedValues
        )
    }

    @Test
    fun `a list with no pairs finishes immediately`() = runTest {
        dataSource.saveHMCList(HMCLists(id = LIST_ID, name = "Empty"))

        val state = viewModel().hmcSortUIState.first { it != HMCSortUIState.Loading }

        // With no pairs, index 0 == size 0, so the screen goes straight to done
        assertEquals(HMCSortUIState.DoneSorting, state)
    }

    private companion object {
        const val LIST_ID = "list-1"
    }
}
