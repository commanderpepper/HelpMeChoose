package commanderpepper.helpmechoose.ui.detail

import androidx.lifecycle.SavedStateHandle
import commanderpepper.helpmechoose.domain.FakeChoiceListRepository
import commanderpepper.helpmechoose.domain.FakeSettingsRepository
import commanderpepper.helpmechoose.domain.model.Answer
import commanderpepper.helpmechoose.domain.model.ChoiceList
import commanderpepper.helpmechoose.domain.model.Comparison
import commanderpepper.helpmechoose.domain.model.ExportSettings
import commanderpepper.helpmechoose.domain.model.Placing
import commanderpepper.helpmechoose.domain.usecase.ObserveExportSettingsUseCase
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
    private val settings = FakeSettingsRepository()

    private fun viewModelFor(listId: String) = HMCDetailViewModel(
        savedStateHandle = SavedStateHandle(mapOf("listId" to listId)),
        observeRankedList = ObserveRankedListUseCase(repository),
        observeExportSettings = ObserveExportSettingsUseCase(settings)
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
        assertEquals(3, result.third.place)
    }

    @Test
    fun `an unsorted list puts everyone on the top step`() = runTest {
        saveList(Comparison("Chips", "Cookies", Answer.NEITHER), Comparison("Chips", "Pretzels", null))

        val result = viewModelFor(LIST_ID).successState()

        assertEquals(setOf("Chips", "Cookies", "Pretzels"), result.first!!.names.toSet())
        assertEquals(0, result.first.points)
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

    @Test
    fun `the export text numbers the items by place, tied items sharing a number`() = runTest {
        saveList(
            Comparison("Chips", "Cookies", Answer.SECOND),  // Cookies +1, Chips -1
            Comparison("Chips", "Pretzels", Answer.NEITHER),
            Comparison("Cookies", "Pretzels", Answer.FIRST), // Cookies +1, Pretzels -1
            Comparison("Chips", "Nuts", Answer.FIRST),       // Chips +1, Nuts -1
            Comparison("Cookies", "Nuts", Answer.NEITHER),
            Comparison("Nuts", "Pretzels", Answer.SECOND)    // Pretzels +1, Nuts -1
        )

        val result = viewModelFor(LIST_ID).successState()

        // Cookies 2; Chips and Pretzels tie on 0; Nuts -2
        val tied = result.second!!.names
        assertEquals(listOf("Snacks", "1. Cookies") + tied.map { "2. $it" } + "4. Nuts", result.exportText.lines())
        assertEquals(setOf("Chips", "Pretzels"), tied.toSet())
    }

    @Test
    fun `with numbering off the export text has the bare names, and follows the setting as it changes`() = runTest {
        saveList(
            Comparison("Chips", "Cookies", Answer.FIRST),
            Comparison("Chips", "Pretzels", Answer.FIRST),
            Comparison("Cookies", "Pretzels", Answer.SECOND)
        )
        val viewModel = viewModelFor(LIST_ID)
        assertEquals("Snacks\n1. Chips\n2. Pretzels\n3. Cookies", viewModel.successState().exportText)

        settings.exportSettings.value = ExportSettings(numberItems = false)

        // An open Detail picks up the change without being reopened
        val plain = "Snacks\nChips\nPretzels\nCookies"
        viewModel.hmcDetailUIState.first { (it as? HMCDetailUIState.Success)?.hmcDetailList?.exportText == plain }
    }
}
