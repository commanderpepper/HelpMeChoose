package commanderpepper.helpmechoose.ui.detail

import androidx.lifecycle.SavedStateHandle
import commanderpepper.helpmechoose.domain.FakeChoiceListRepository
import commanderpepper.helpmechoose.domain.model.Answer
import commanderpepper.helpmechoose.domain.model.ChoiceList
import commanderpepper.helpmechoose.domain.model.Comparison
import commanderpepper.helpmechoose.domain.model.Trophy
import commanderpepper.helpmechoose.domain.usecase.ObserveRankedListUseCase
import commanderpepper.helpmechoose.ui.MainDispatcherRule
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class HMCDetailViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeChoiceListRepository()

    private fun viewModelFor(listId: String) = HMCDetailViewModel(
        savedStateHandle = SavedStateHandle(mapOf("listId" to listId)),
        observeRankedList = ObserveRankedListUseCase(repository)
    )

    private suspend fun saveList(vararg comparisons: Comparison) {
        repository.saveNewList(ChoiceList(id = LIST_ID, name = "Snacks"), comparisons.toList())
    }

    private suspend fun HMCDetailViewModel.successState(): HMCDetailListUI =
        (hmcDetailUIState.first { it is HMCDetailUIState.Success } as HMCDetailUIState.Success).hmcDetailList

    @Test
    fun `answers move points and items are ranked by score`() = runTest {
        saveList(
            Comparison("Chips", "Cookies", Answer.FIRST),    // Chips +1, Cookies -1
            Comparison("Chips", "Pretzels", Answer.FIRST),   // Chips +1, Pretzels -1
            Comparison("Cookies", "Pretzels", Answer.SECOND) // Pretzels +1, Cookies -1
        )

        val result = viewModelFor(LIST_ID).successState()

        assertEquals("Snacks", result.name)
        assertEquals(
            listOf("Chips" to 2, "Pretzels" to 0, "Cookies" to -2),
            result.items.map { it.itemName to it.value }
        )
    }

    @Test
    fun `neither and unanswered leave items at zero`() = runTest {
        saveList(Comparison("Chips", "Cookies", Answer.NEITHER), Comparison("Chips", "Pretzels", null))

        val result = viewModelFor(LIST_ID).successState()

        assertTrue(result.items.all { it.value == 0 })
        assertEquals(setOf("Chips", "Cookies", "Pretzels"), result.items.map { it.itemName }.toSet())
    }

    @Test
    fun `top three get gold, silver and bronze trophies and bigger sizes, the rest get none`() = runTest {
        saveList(
            Comparison("A", "B", Answer.FIRST),
            Comparison("A", "C", Answer.FIRST),
            Comparison("A", "D", Answer.FIRST),
            Comparison("B", "C", Answer.FIRST),
            Comparison("B", "D", Answer.FIRST),
            Comparison("C", "D", Answer.FIRST)
        )

        val items = viewModelFor(LIST_ID).successState().items

        assertEquals(listOf("A", "B", "C", "D"), items.map { it.itemName })
        assertEquals(
            listOf(Trophy.GOLD, Trophy.SILVER, Trophy.BRONZE),
            items.take(3).map { it.trophy }
        )
        assertEquals(listOf(24, 20, 16), items.take(3).map { it.textSize })
        assertNull(items[3].trophy)
        assertEquals(12, items[3].textSize)
    }

    @Test
    fun `a list with no pairs shows Error`() = runTest {
        repository.saveNewList(ChoiceList(id = LIST_ID, name = "Empty"), emptyList())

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
