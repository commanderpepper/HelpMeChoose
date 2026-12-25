package commanderpepper.helpmechoose.ui.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import commanderpepper.helpmechoose.domain.model.Placing
import commanderpepper.helpmechoose.domain.model.SortProgress
import commanderpepper.helpmechoose.domain.ranking.placeItems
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
                val placings = placeItems(rankedList.items)
                HMCDetailUIState.Success(
                    HMCDetailListUI(
                        id = rankedList.list.id,
                        name = rankedList.list.name,
                        first = placings.firstOrNull { it.place == 1 },
                        second = placings.firstOrNull { it.place == 2 },
                        third = placings.firstOrNull { it.place == 3 },
                        rest = placings.filter { it.place > 3 },
                        progress = rankedList.progress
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
}

sealed class HMCDetailUIState() {
    object Loading : HMCDetailUIState()
    object Error : HMCDetailUIState()
    data class Success(val hmcDetailList: HMCDetailListUI) : HMCDetailUIState()

}

/**
 * A list's results: the three podium steps, then every place after 3rd. A step is null when a tie
 * above it took its place (two items sharing 1st leaves no 2nd).
 */
data class HMCDetailListUI(
    val id: String,
    val name: String,
    val first: Placing?,
    val second: Placing?,
    val third: Placing?,
    val rest: List<Placing>,
    val progress: SortProgress = SortProgress(answered = 0, total = 0)
)
