package commanderpepper.helpmechoose.ui.edit

import androidx.lifecycle.SavedStateHandle
import commanderpepper.helpmechoose.domain.FakeChoiceListRepository
import commanderpepper.helpmechoose.domain.model.Answer
import commanderpepper.helpmechoose.domain.model.ChoiceList
import commanderpepper.helpmechoose.domain.model.Comparison
import commanderpepper.helpmechoose.domain.usecase.ObserveRankedListUseCase
import commanderpepper.helpmechoose.domain.usecase.UpdateListUseCase
import commanderpepper.helpmechoose.ui.MainDispatcherRule
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class HMCEditListViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeChoiceListRepository()

    private suspend fun editDrinks(): HMCEditListViewModel {
        // Juice beat Coffee, Coffee beat Tea: ranked Juice, Coffee, Tea
        repository.saveNewList(
            ChoiceList(LIST_ID, "Drinks"),
            listOf(
                Comparison("Coffee", "Juice", Answer.SECOND),
                Comparison("Coffee", "Tea", Answer.FIRST),
                Comparison("Juice", "Tea", Answer.FIRST)
            )
        )
        return viewModelFor(LIST_ID).also { viewModel -> viewModel.state.first { !it.isLoading } }
    }

    private fun viewModelFor(listId: String) = HMCEditListViewModel(
        savedStateHandle = SavedStateHandle(mapOf("listId" to listId)),
        observeRankedList = ObserveRankedListUseCase(repository),
        updateList = UpdateListUseCase(repository)
    )

    @Test
    fun `the form is filled in with the list, items in ranked order`() = runTest {
        val state = editDrinks().state.value

        assertEquals("Drinks", state.name)
        assertEquals(listOf("Juice", "Coffee", "Tea"), state.items.map { it.text })
        assertEquals(listOf("Juice", "Coffee", "Tea"), state.items.map { it.original })
    }

    @Test
    fun `save stays off until something changes, and again once it's changed back`() = runTest {
        val viewModel = editDrinks()
        assertFalse(viewModel.state.value.canSave)

        viewModel.setName("Hot drinks")
        assertTrue(viewModel.state.value.canSave)

        viewModel.setName("Drinks ")
        assertFalse(viewModel.state.value.canSave)

        viewModel.setDraft("Water")
        assertTrue(viewModel.state.value.canSave)
    }

    @Test
    fun `saving keeps renamed items' answers and adds the new item unanswered`() = runTest {
        val viewModel = editDrinks()
        val coffee = viewModel.state.value.items.first { it.text == "Coffee" }
        val tea = viewModel.state.value.items.first { it.text == "Tea" }
        viewModel.updateItem(coffee.id, "Espresso")
        viewModel.removeItem(tea.id)
        viewModel.setDraft("Water")

        viewModel.save()

        assertEquals(LIST_ID, viewModel.state.first { it.savedListId != null }.savedListId)
        assertEquals(
            listOf(
                Comparison("Espresso", "Juice", Answer.SECOND),
                Comparison("Espresso", "Water", null),
                Comparison("Juice", "Water", null)
            ),
            repository.storedComparisons(LIST_ID)
        )
    }

    @Test
    fun `a list that doesn't exist is reported missing`() = runTest {
        val viewModel = viewModelFor("gone")

        assertTrue(viewModel.isMissing.first { it })
    }

    private companion object {
        const val LIST_ID = "drinks"
    }
}
