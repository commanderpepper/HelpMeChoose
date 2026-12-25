package commanderpepper.helpmechoose.ui.sort

import androidx.lifecycle.SavedStateHandle
import commanderpepper.helpmechoose.domain.FakeChoiceListRepository
import commanderpepper.helpmechoose.domain.model.Answer
import commanderpepper.helpmechoose.domain.model.ChoiceList
import commanderpepper.helpmechoose.domain.model.Comparison
import commanderpepper.helpmechoose.domain.usecase.AnswerComparisonUseCase
import commanderpepper.helpmechoose.domain.usecase.GetComparisonsToAskUseCase
import commanderpepper.helpmechoose.ui.MainDispatcherRule
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class HMCSortViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeChoiceListRepository()

    private suspend fun createList(vararg items: String) {
        val pairs = mutableListOf<Comparison>()
        for (i in items.indices) for (j in i + 1 until items.size) pairs += Comparison(items[i], items[j], null)
        repository.saveNewList(ChoiceList(id = LIST_ID, name = "Snacks"), pairs)
    }

    private fun viewModel() = HMCSortViewModel(
        savedStateHandle = SavedStateHandle(mapOf("listId" to LIST_ID)),
        getComparisonsToAsk = GetComparisonsToAskUseCase(repository),
        answerComparison = AnswerComparisonUseCase(repository)
    )

    private fun pair(keyOne: String, keyTwo: String) =
        HMCSortUIState.Success(HMCSortUI(listId = LIST_ID, keyOne = keyOne, keyTwo = keyTwo))

    @Test
    fun `each pair is shown once, in order, then sorting is done`() = runTest {
        createList("Chips", "Cookies", "Pretzels")
        val viewModel = viewModel()

        viewModel.hmcSortUIState.first { it == pair("Chips", "Cookies") }
        viewModel.answer("Chips", "Cookies", Answer.FIRST)

        viewModel.hmcSortUIState.first { it == pair("Chips", "Pretzels") }
        viewModel.answer("Chips", "Pretzels", Answer.FIRST)

        viewModel.hmcSortUIState.first { it == pair("Cookies", "Pretzels") }
        viewModel.answer("Cookies", "Pretzels", Answer.SECOND)

        viewModel.hmcSortUIState.first { it == HMCSortUIState.DoneSorting }
    }

    @Test
    fun `answers are saved`() = runTest {
        createList("Chips", "Cookies")
        val viewModel = viewModel()
        viewModel.hmcSortUIState.first { it == pair("Chips", "Cookies") }

        viewModel.answer("Chips", "Cookies", Answer.SECOND)
        viewModel.hmcSortUIState.first { it == HMCSortUIState.DoneSorting }

        assertEquals(listOf(Comparison("Chips", "Cookies", Answer.SECOND)), repository.storedComparisons(LIST_ID))
    }

    @Test
    fun `a quick second tap on the same pair is ignored, so no pair is skipped`() = runTest {
        createList("Chips", "Cookies", "Pretzels")
        val viewModel = viewModel()
        viewModel.hmcSortUIState.first { it == pair("Chips", "Cookies") }

        // Two taps on the pair that was on screen, before the screen showed the next one
        viewModel.answer("Chips", "Cookies", Answer.FIRST)
        viewModel.answer("Chips", "Cookies", Answer.SECOND)

        // The second tap didn't answer anything: the next pair is still waiting, unanswered
        assertEquals(pair("Chips", "Pretzels"), viewModel.hmcSortUIState.value)
        assertEquals(
            listOf(
                Comparison("Chips", "Cookies", Answer.FIRST),
                Comparison("Chips", "Pretzels", null),
                Comparison("Cookies", "Pretzels", null)
            ),
            repository.storedComparisons(LIST_ID)
        )
    }

    @Test
    fun `sorting again starts over with every pair`() = runTest {
        createList("Chips", "Cookies")
        repository.saveAnswer(LIST_ID, Comparison("Chips", "Cookies", Answer.FIRST))

        val state = viewModel().hmcSortUIState.first { it != HMCSortUIState.Loading }

        assertEquals(pair("Chips", "Cookies"), state)
    }

    @Test
    fun `a list with no pairs finishes immediately`() = runTest {
        repository.saveNewList(ChoiceList(id = LIST_ID, name = "Empty"), emptyList())

        val state = viewModel().hmcSortUIState.first { it != HMCSortUIState.Loading }

        assertEquals(HMCSortUIState.DoneSorting, state)
    }

    private companion object {
        const val LIST_ID = "list-1"
    }
}
