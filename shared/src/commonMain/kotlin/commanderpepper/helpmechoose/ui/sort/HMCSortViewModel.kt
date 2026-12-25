package commanderpepper.helpmechoose.ui.sort

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import commanderpepper.helpmechoose.domain.model.Answer
import commanderpepper.helpmechoose.domain.model.Comparison
import commanderpepper.helpmechoose.domain.model.SortMode
import commanderpepper.helpmechoose.domain.usecase.AnswerComparisonUseCase
import commanderpepper.helpmechoose.domain.usecase.GetComparisonsToAskUseCase
import commanderpepper.helpmechoose.ui.navigation.SortRoute
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Asks each pair of a list in turn. The pairs are loaded once when the screen opens, so saving an
 * answer doesn't change what's left to ask.
 */
class HMCSortViewModel(
    savedStateHandle: SavedStateHandle,
    private val getComparisonsToAsk: GetComparisonsToAskUseCase,
    private val answerComparison: AnswerComparisonUseCase
): ViewModel() {
    private val listId: String = savedStateHandle.toRoute<SortRoute>().listId

    private val _hmcSortUIState = MutableStateFlow<HMCSortUIState>(HMCSortUIState.Loading)
    val hmcSortUIState: StateFlow<HMCSortUIState> = _hmcSortUIState.asStateFlow()

    private var remaining: List<Comparison> = emptyList()
    // The latest save; each save waits for the one before it, so answers are written in order
    private var lastSave: Job? = null

    init {
        viewModelScope.launch {
            // The Sort screen always starts over; RESUME is there for a future "continue sorting"
            remaining = try {
                getComparisonsToAsk(listId, SortMode.START_OVER)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _hmcSortUIState.value = HMCSortUIState.Error
                return@launch
            }
            showNext()
        }
    }

    /**
     * Answers the pair [keyOne]/[keyTwo]. Ignored unless that pair is the one on screen, so a quick
     * second tap can't answer the next pair or skip one.
     */
    fun answer(keyOne: String, keyTwo: String, answer: Answer) {
        val current = remaining.firstOrNull() ?: return
        if (current.first != keyOne || current.second != keyTwo) return

        remaining = remaining.drop(1)
        val previousSave = lastSave
        val save = viewModelScope.launch {
            previousSave?.join()
            answerComparison(listId, current, answer)
        }
        lastSave = save

        if (remaining.isEmpty()) {
            // Finish only once every answer is saved: leaving the screen ends the ViewModel's saves.
            // Until then the last pair stays on screen, and taps on it are ignored (nothing remains)
            viewModelScope.launch {
                save.join()
                _hmcSortUIState.value = HMCSortUIState.DoneSorting
            }
        } else {
            showNext()
        }
    }

    private fun showNext() {
        val next = remaining.firstOrNull()
        _hmcSortUIState.value = if (next == null) {
            HMCSortUIState.DoneSorting
        } else {
            HMCSortUIState.Success(HMCSortUI(listId = listId, keyOne = next.first, keyTwo = next.second))
        }
    }
}

data class HMCSortUI(val listId: String, val keyOne: String, val keyTwo: String)

sealed class HMCSortUIState(){
    object Loading: HMCSortUIState()
    object Error: HMCSortUIState()
    object DoneSorting: HMCSortUIState()
    data class Success(val hmcSortUI: HMCSortUI): HMCSortUIState()

}
