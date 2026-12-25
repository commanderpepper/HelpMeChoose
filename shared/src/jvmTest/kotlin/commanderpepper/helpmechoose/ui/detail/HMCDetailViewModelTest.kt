package commanderpepper.helpmechoose.ui.detail

import androidx.lifecycle.SavedStateHandle
import commanderpepper.helpmechoose.domain.FakeChoiceListRepository
import commanderpepper.helpmechoose.domain.model.Answer
import commanderpepper.helpmechoose.domain.model.ChoiceList
import commanderpepper.helpmechoose.domain.model.Comparison
import commanderpepper.helpmechoose.domain.model.Placing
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
    fun `the top three stand on the podium, one each`() = runTest {
        saveList(
            Comparison("Chips", "Cookies", Answer.FIRST),    // Chips +1, Cookies -1
            Comparison("Chips", "Pretzels", Answer.FIRST),   // Chips +1, Pretzels -1
            Comparison("Cookies", "Pretzels", Answer.SECOND) // Pretzels +1, Cookies -1
        )

        val result = viewModelFor(LIST_ID).successState()

        assertEquals("Snacks", result.name)
        assertEquals(Placing(1, 2, listOf("Chips")), result.first)
        assertEquals(Placing(2, 0, listOf("Pretzels")), result.second)
        assertEquals(Placing(3, -2, listOf("Cookies")), result.third)
        assertTrue(result.rest.isEmpty())
    }

    @Test
    fun `places after 3rd go in the rest of the list`() = runTest {
        saveList(
            Comparison("A", "B", Answer.FIRST),
            Comparison("A", "C", Answer.FIRST),
            Comparison("A", "D", Answer.FIRST),
            Comparison("B", "C", Answer.FIRST),
            Comparison("B", "D", Answer.FIRST),
            Comparison("C", "D", Answer.FIRST)
        )

        val result = viewModelFor(LIST_ID).successState()

        assertEquals(listOf("A", "B", "C"), listOfNotNull(result.first, result.second, result.third).flatMap { it.names })
        assertEquals(listOf(Placing(4, -3, listOf("D"))), result.rest)
    }

    @Test
    fun `a tie for first shares the top step and leaves 2nd empty`() = runTest {
        // A and B both beat C and D; A-B and C-D are "Neither": A 2, B 2, C -2, D -2
        saveList(
            Comparison("A", "B", Answer.NEITHER),
            Comparison("A", "C", Answer.FIRST),
            Comparison("A", "D", Answer.FIRST),
            Comparison("B", "C", Answer.FIRST),
            Comparison("B", "D", Answer.FIRST),
            Comparison("C", "D", Answer.NEITHER)
        )

        val result = viewModelFor(LIST_ID).successState()

        assertEquals(setOf("A", "B"), result.first!!.names.toSet())
        assertNull(result.second)
        assertEquals(setOf("C", "D"), result.third!!.names.toSet())
        assertEquals(3, result.third!!.place)
    }

    @Test
    fun `an unsorted list puts everyone on the top step`() = runTest {
        saveList(Comparison("Chips", "Cookies", Answer.NEITHER), Comparison("Chips", "Pretzels", null))

        val result = viewModelFor(LIST_ID).successState()

        assertEquals(setOf("Chips", "Cookies", "Pretzels"), result.first!!.names.toSet())
        assertEquals(0, result.first!!.points)
        assertNull(result.second)
        assertNull(result.third)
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
