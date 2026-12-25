package commanderpepper.helpmechoose.ui.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import commanderpepper.helpmechoose.domain.model.RankedItem
import commanderpepper.helpmechoose.domain.model.Trophy
import commanderpepper.helpmechoose.domain.usecase.ObserveRankedListUseCase
import commanderpepper.helpmechoose.ui.navigation.DetailRoute
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class HMCDetailViewModel(
    savedStateHandle: SavedStateHandle,
    observeRankedList: ObserveRankedListUseCase
) : ViewModel() {

    private val listId: String = savedStateHandle.toRoute<DetailRoute>().listId

    val hmcDetailUIState: StateFlow<HMCDetailUIState> =
        observeRankedList(listId).map { rankedList ->
            if (rankedList != null && rankedList.items.isNotEmpty()) {
                HMCDetailUIState.Success(
                    HMCDetailListUI(
                        id = rankedList.list.id,
                        name = rankedList.list.name,
                        items = rankedList.items.map { it.toDetailListItem() }
                    )
                )
            } else {
                HMCDetailUIState.Error
            }
        }.catch { emit(HMCDetailUIState.Error) }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            HMCDetailUIState.Loading
        )

    // The detail screen makes the top three bigger: gold largest, then silver, then bronze
    private fun RankedItem.toDetailListItem(): HMCDetailListItem {
        val size = when (trophy) {
            Trophy.GOLD -> 24
            Trophy.SILVER -> 20
            Trophy.BRONZE -> 16
            null -> null
        }
        return HMCDetailListItem(
            itemName = name,
            value = points,
            textSize = size ?: 12,
            itemSize = size ?: 16,
            trophy = trophy
        )
    }
}

sealed class HMCDetailUIState() {
    object Loading : HMCDetailUIState()
    object Error : HMCDetailUIState()
    data class Success(val hmcDetailList: HMCDetailListUI) : HMCDetailUIState()

}

data class HMCDetailListUI(val id: String, val name: String, val items: List<HMCDetailListItem>)

data class HMCDetailListItem(
    val itemName: String,
    val value: Int,
    val textSize: Int = 12,
    val itemSize: Int = 16,
    val trophy: Trophy? = null
)
