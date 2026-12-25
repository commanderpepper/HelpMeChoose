package commanderpepper.helpmechoose.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import commanderpepper.helpmechoose.domain.usecase.DeleteListUseCase
import commanderpepper.helpmechoose.domain.usecase.ObserveListsUseCase
import commanderpepper.helpmechoose.uimodel.HMCItem
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HMCHomeViewModel(
    observeLists: ObserveListsUseCase,
    private val deleteListUseCase: DeleteListUseCase
) : ViewModel() {
    val hmcItemList: StateFlow<HomeUIState> = observeLists().map { lists ->
        if (lists.isNotEmpty()) {
            HomeUIState.Success(lists.map { list -> HMCItem(id = list.id, name = list.name) })
        } else {
            HomeUIState.NoData()
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = HomeUIState.Loading
    )

    fun deleteList(listId: String) {
        viewModelScope.launch {
            deleteListUseCase(listId)
        }
    }

}

sealed class HomeUIState() {
    object Loading : HomeUIState()
    data class Success(val hmcItems: List<HMCItem>) : HomeUIState()
    data class NoData(val message: String = "Add a list!") : HomeUIState()
}
