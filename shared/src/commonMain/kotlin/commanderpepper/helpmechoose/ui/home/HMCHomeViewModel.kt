package commanderpepper.helpmechoose.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import commanderpepper.helpmechoose.domain.usecase.DeleteListUseCase
import commanderpepper.helpmechoose.domain.usecase.ObserveRankedListsUseCase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HMCHomeViewModel(
    observeRankedLists: ObserveRankedListsUseCase,
    private val deleteListUseCase: DeleteListUseCase
) : ViewModel() {
    val hmcItemList: StateFlow<HomeUIState> = observeRankedLists().map { rankedLists ->
        if (rankedLists.isNotEmpty()) {
            HomeUIState.Success(rankedLists.map { ranked ->
                HMCItem(
                    id = ranked.list.id,
                    name = ranked.list.name,
                    topItems = ranked.items.take(3),
                    progress = ranked.progress
                )
            })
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
