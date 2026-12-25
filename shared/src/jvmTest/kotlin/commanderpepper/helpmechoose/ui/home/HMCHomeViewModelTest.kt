package commanderpepper.helpmechoose.ui.home

import commanderpepper.helpmechoose.domain.FakeChoiceListRepository
import commanderpepper.helpmechoose.domain.model.ChoiceList
import commanderpepper.helpmechoose.domain.model.Comparison
import commanderpepper.helpmechoose.domain.usecase.DeleteListUseCase
import commanderpepper.helpmechoose.domain.usecase.ObserveListsUseCase
import commanderpepper.helpmechoose.ui.MainDispatcherRule
import commanderpepper.helpmechoose.uimodel.HMCItem
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class HMCHomeViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeChoiceListRepository()

    private fun viewModel() = HMCHomeViewModel(
        observeLists = ObserveListsUseCase(repository),
        deleteListUseCase = DeleteListUseCase(repository)
    )

    @Test
    fun `no saved lists shows NoData`() = runTest {
        val state = viewModel().hmcItemList.first { it !is HomeUIState.Loading }

        assertTrue(state is HomeUIState.NoData)
    }

    @Test
    fun `saved lists are mapped to HMCItems`() = runTest {
        repository.saveNewList(ChoiceList(id = "1", name = "Snacks"), emptyList())
        repository.saveNewList(ChoiceList(id = "2", name = "Drinks"), emptyList())

        val state = viewModel().hmcItemList.first { it is HomeUIState.Success }

        assertEquals(
            listOf(HMCItem(id = "1", name = "Snacks"), HMCItem(id = "2", name = "Drinks")),
            (state as HomeUIState.Success).hmcItems
        )
    }

    @Test
    fun `deleting the last list shows NoData`() = runTest {
        repository.saveNewList(ChoiceList(id = "1", name = "Snacks"), listOf(Comparison("Chips", "Nuts", null)))
        val viewModel = viewModel()
        viewModel.hmcItemList.first { it is HomeUIState.Success }

        viewModel.deleteList("1")

        val state = viewModel.hmcItemList.first { it is HomeUIState.NoData }
        assertTrue(state is HomeUIState.NoData)
        assertTrue(repository.storedLists.isEmpty())
        assertTrue(repository.storedComparisons("1").isEmpty())
    }
}
