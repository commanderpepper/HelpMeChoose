package commanderpepper.helpmechoose.ui.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import commanderpepper.helpmechoose.domain.model.Placing
import commanderpepper.helpmechoose.domain.model.SortProgress
import commanderpepper.helpmechoose.domain.ranking.placeItems
import commanderpepper.helpmechoose.domain.transfer.exportText
import commanderpepper.helpmechoose.domain.usecase.ObserveExportSettingsUseCase
import commanderpepper.helpmechoose.domain.usecase.ObserveRankedListUseCase
import commanderpepper.helpmechoose.ui.navigation.DetailRoute
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

class HMCDetailViewModel(
    savedStateHandle: SavedStateHandle,
    observeRankedList: ObserveRankedListUseCase,
    observeExportSettings: ObserveExportSettingsUseCase
) : ViewModel() {

    private val listId: String = savedStateHandle.toRoute<DetailRoute>().listId

    val hmcDetailUIState: StateFlow<HMCDetailUIState> =
        // The copy text follows the export setting too, so it's right even if that changes while open
        combine(observeRankedList(listId), observeExportSettings()) { rankedList, exportSettings ->
            if (rankedList != null && rankedList.items.isNotEmpty()) {
                val placings = placeItems(rankedList.items)
                val first = placings.firstOrNull { it.place == 1 }
                val second = placings.firstOrNull { it.place == 2 }
                val third = placings.firstOrNull { it.place == 3 }
                val rest = placings.filter { it.place > 3 }
                HMCDetailUIState.Success(
                    HMCDetailListUI(
                        id = rankedList.list.id,
                        name = rankedList.list.name,
                        first = first,
                        second = second,
                        third = third,
                        rest = rest,
                        progress = rankedList.progress,
                        // In the order Detail shows them: the podium, then the rest
                        exportText = exportText(
                            name = rankedList.list.name,
                            placings = listOfNotNull(first, second, third) + rest,
                            settings = exportSettings
                        )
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
    val progress: SortProgress = SortProgress(answered = 0, total = 0),
    /** The list as plain text for copying: its name, then its items in ranked order, numbered if set to. */
    val exportText: String = ""
)
