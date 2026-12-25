package commanderpepper.helpmechoose.ui.home

import commanderpepper.helpmechoose.domain.FakeChoiceListRepository
import commanderpepper.helpmechoose.domain.model.Answer
import commanderpepper.helpmechoose.domain.model.ChoiceList
import commanderpepper.helpmechoose.domain.model.Comparison
import commanderpepper.helpmechoose.domain.model.RankedItem
import commanderpepper.helpmechoose.domain.model.Trophy
import commanderpepper.helpmechoose.domain.usecase.DeleteListUseCase
import commanderpepper.helpmechoose.domain.usecase.ObserveRankedListsUseCase
import commanderpepper.helpmechoose.ui.MainDispatcherRule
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
        observeRankedLists = ObserveRankedListsUseCase(repository),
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
    fun `each list carries its top three items with trophies`() = runTest {
        // Drinks: Juice beats everything, Coffee beats Tea and Water, Tea beats Water
        // -> Juice 3, Coffee 1, Tea -1, Water -3
        repository.saveNewList(
            ChoiceList(id = "1", name = "Drinks"),
            listOf(
                Comparison("Coffee", "Juice", Answer.SECOND),
                Comparison("Coffee", "Tea", Answer.FIRST),
                Comparison("Coffee", "Water", Answer.FIRST),
                Comparison("Juice", "Tea", Answer.FIRST),
                Comparison("Juice", "Water", Answer.FIRST),
                Comparison("Tea", "Water", Answer.FIRST)
            )
        )
        // Snacks: not sorted yet, so both items are on 0 points
        repository.saveNewList(ChoiceList(id = "2", name = "Snacks"), listOf(Comparison("Chips", "Nuts", null)))

        val items = (viewModel().hmcItemList.first { it is HomeUIState.Success } as HomeUIState.Success).hmcItems

        assertEquals(
            listOf(
                RankedItem("Juice", 3, Trophy.GOLD),
                RankedItem("Coffee", 1, Trophy.SILVER),
                RankedItem("Tea", -1, Trophy.BRONZE)
            ),
            items.first { it.id == "1" }.topItems
        )
        assertEquals(
            listOf(0, 0),
            items.first { it.id == "2" }.topItems.map { it.points }
        )
    }

    @Test
    fun `top items update after sorting`() = runTest {
        val pair = Comparison("Coffee", "Tea", null)
        repository.saveNewList(ChoiceList(id = "1", name = "Drinks"), listOf(pair))
        val viewModel = viewModel()
        viewModel.hmcItemList.first { it is HomeUIState.Success }

        repository.saveAnswer("1", pair.copy(answer = Answer.SECOND))

        val state = viewModel.hmcItemList.first { state ->
            state is HomeUIState.Success && state.hmcItems.single().topItems.first().name == "Tea"
        }
        assertEquals(
            listOf(RankedItem("Tea", 1, Trophy.GOLD), RankedItem("Coffee", -1, Trophy.SILVER)),
            (state as HomeUIState.Success).hmcItems.single().topItems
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
