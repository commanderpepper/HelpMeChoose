package commanderpepper.helpmechoose.ui.home

import commanderpepper.helpmechoose.database.model.HMCLists
import commanderpepper.helpmechoose.ui.FakeHMCListDataSource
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

    private val dataSource = FakeHMCListDataSource()

    @Test
    fun `no saved lists shows NoData`() = runTest {
        val viewModel = HMCHomeViewModel(dataSource)

        val state = viewModel.hmcItemList.first { it !is HomeUIState.Loading }

        assertTrue(state is HomeUIState.NoData)
    }

    @Test
    fun `saved lists are mapped to HMCItems`() = runTest {
        dataSource.saveHMCList(HMCLists(id = "1", name = "Snacks"))
        dataSource.saveHMCList(HMCLists(id = "2", name = "Drinks"))
        val viewModel = HMCHomeViewModel(dataSource)

        val state = viewModel.hmcItemList.first { it is HomeUIState.Success }

        assertEquals(
            listOf(HMCItem(id = "1", name = "Snacks"), HMCItem(id = "2", name = "Drinks")),
            (state as HomeUIState.Success).hmcItems
        )
    }

    @Test
    fun `deleting the last list shows NoData`() = runTest {
        dataSource.saveHMCList(HMCLists(id = "1", name = "Snacks"))
        val viewModel = HMCHomeViewModel(dataSource)
        viewModel.hmcItemList.first { it is HomeUIState.Success }

        viewModel.deleteList("1")

        val state = viewModel.hmcItemList.first { it is HomeUIState.NoData }
        assertTrue(state is HomeUIState.NoData)
        assertTrue(dataSource.storedLists.isEmpty())
    }
}
