package commanderpepper.helpmechoose.ui.newlist

import commanderpepper.helpmechoose.domain.FakeChoiceListRepository
import commanderpepper.helpmechoose.domain.model.ChoiceList
import commanderpepper.helpmechoose.domain.model.Comparison
import commanderpepper.helpmechoose.domain.usecase.CreateListUseCase
import commanderpepper.helpmechoose.ui.MainDispatcherRule
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class HMCNewListViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeChoiceListRepository()
    private val viewModel = HMCNewListViewModel(CreateListUseCase(repository, newId = { "new-id" }))

    @Test
    fun `name and items are added, empty input is ignored`() {
        viewModel.addName("Snacks")
        viewModel.addName("")
        viewModel.addItem("Chips")
        viewModel.addItem("")
        viewModel.addItem("Cookies")

        assertEquals(
            NewListUIState(name = "Snacks", values = listOf("Chips", "Cookies")),
            viewModel.newListUIState.value
        )
    }

    @Test
    fun `removing an item drops it from the list`() {
        viewModel.addItem("Chips")
        viewModel.addItem("Cookies")

        viewModel.removeItem("Chips")

        assertEquals(listOf("Cookies"), viewModel.newListUIState.value.values)
    }

    @Test
    fun `saving with no name and no items explains both`() {
        viewModel.saveToDB()

        assertEquals(
            SaveToDBStates.Error("You've got no name for your list and no items either"),
            viewModel.saveToDBStates.value
        )
    }

    @Test
    fun `saving items without a name asks for a name`() {
        viewModel.addItem("Chips")
        viewModel.addItem("Cookies")

        viewModel.saveToDB()

        assertEquals(
            SaveToDBStates.Error("You've got no name for your list"),
            viewModel.saveToDBStates.value
        )
    }

    @Test
    fun `saving a name without items asks for items`() {
        viewModel.addName("Snacks")

        viewModel.saveToDB()

        assertEquals(
            SaveToDBStates.Error("You've got no items in your list"),
            viewModel.saveToDBStates.value
        )
    }

    @Test
    fun `saving a single item is rejected`() {
        viewModel.addName("Snacks")
        viewModel.addItem("Chips")

        viewModel.saveToDB()

        assertEquals(SaveToDBStates.Error("That's hardly a list"), viewModel.saveToDBStates.value)
    }

    @Test
    fun `dismissing an error resets the save state`() {
        viewModel.saveToDB()

        viewModel.dismissClicked()

        assertEquals(SaveToDBStates.NoAction, viewModel.saveToDBStates.value)
    }

    @Test
    fun `saving a valid list stores it with every pair unanswered`() = runTest {
        viewModel.addName("Snacks")
        listOf("Chips", "Cookies", "Pretzels").forEach(viewModel::addItem)

        viewModel.saveToDB()
        viewModel.saveToDBStates.first { it == SaveToDBStates.Success }

        assertEquals(listOf(ChoiceList("new-id", "Snacks")), repository.storedLists)
        assertEquals(
            listOf(
                Comparison("Chips", "Cookies", null),
                Comparison("Chips", "Pretzels", null),
                Comparison("Cookies", "Pretzels", null)
            ),
            repository.storedComparisons("new-id")
        )
    }

    @Test
    fun `an invalid list saves nothing`() = runTest {
        viewModel.addName("Snacks")
        viewModel.addItem("Chips")

        viewModel.saveToDB()

        assertTrue(repository.storedLists.isEmpty())
    }
}
