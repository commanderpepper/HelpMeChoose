package commanderpepper.helpmechoose.ui.sort

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import commanderpepper.helpmechoose.domain.model.Answer
import commanderpepper.helpmechoose.domain.model.Comparison
import commanderpepper.helpmechoose.domain.model.RankedItem
import commanderpepper.helpmechoose.domain.model.SortMode
import commanderpepper.helpmechoose.domain.ranking.rankItems
import commanderpepper.helpmechoose.domain.usecase.AnswerComparisonUseCase
import commanderpepper.helpmechoose.domain.usecase.ClearAnswersUseCase
import commanderpepper.helpmechoose.domain.usecase.StartSortUseCase
import commanderpepper.helpmechoose.ui.navigation.SortRoute
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Asks each pair of a list in turn, with a live ranking below. The pairs are loaded once when the
 * screen opens, so saving an answer doesn't change what's left to ask.
 *
 * Starting over asks every pair and the live ranking starts with every item on 0 points. Continuing
 * asks only the pairs not answered yet, and the live ranking starts from the answers so far. Each
 * answer is saved as it's given.
 */
class HMCSortViewModel(
    savedStateHandle: SavedStateHandle,
    private val startSort: StartSortUseCase,
    private val clearAnswers: ClearAnswersUseCase,
    private val answerComparison: AnswerComparisonUseCase
): ViewModel() {
    private val route = savedStateHandle.toRoute<SortRoute>()
    private val listId: String = route.listId
    private val mode = if (route.resume) SortMode.RESUME else SortMode.START_OVER

    // Starting over clears the old answers with the first new one, not on opening, so leaving
    // before answering anything keeps the old results
    private var clearBeforeNextSave = mode == SortMode.START_OVER

    private val _hmcSortUIState = MutableStateFlow<HMCSortUIState>(HMCSortUIState.Loading)
    val hmcSortUIState: StateFlow<HMCSortUIState> = _hmcSortUIState.asStateFlow()

    // Every pair of this sort, with this sort's answers filled in as they're given
    private var pairs: List<Comparison> = emptyList()
    private var remaining: List<Comparison> = emptyList()
    // The latest save; each save waits for the one before it, so answers are written in order
    private var lastSave: Job? = null

    init {
        viewModelScope.launch {
            val session = try {
                startSort(listId, mode)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _hmcSortUIState.value = HMCSortUIState.Error
                return@launch
            }
            pairs = session.pairs
            remaining = session.toAsk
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
        pairs = pairs.map { if (it.first == keyOne && it.second == keyTwo) it.copy(answer = answer) else it }
        val previousSave = lastSave
        val clearFirst = clearBeforeNextSave
        clearBeforeNextSave = false
        val save = viewModelScope.launch {
            previousSave?.join()
            if (clearFirst) clearAnswers(listId)
            answerComparison(listId, current, answer)
        }
        lastSave = save

        if (remaining.isEmpty()) {
            // The last answer still moves the ranking before the screen closes
            show(current)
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
        if (next == null) {
            _hmcSortUIState.value = HMCSortUIState.DoneSorting
        } else {
            show(next)
        }
    }

    private fun show(pair: Comparison) {
        _hmcSortUIState.value = HMCSortUIState.Success(
            hmcSortUI = HMCSortUI(listId = listId, keyOne = pair.first, keyTwo = pair.second),
            ranking = rankItems(pairs),
            pairsLeft = remaining.size,
            totalPairs = pairs.size
        )
    }
}

data class HMCSortUI(val listId: String, val keyOne: String, val keyTwo: String)

sealed class HMCSortUIState(){
    object Loading: HMCSortUIState()
    object Error: HMCSortUIState()
    object DoneSorting: HMCSortUIState()

    /**
     * The pair to ask, and every item ranked by this sort's answers so far. [pairsLeft] counts the
     * pair on screen and the ones after it in this sort; [totalPairs] is every pair of the list.
     */
    data class Success(
        val hmcSortUI: HMCSortUI,
        val ranking: List<RankedItem>,
        val pairsLeft: Int = 0,
        val totalPairs: Int = 0
    ): HMCSortUIState() {
        /** How far through the whole list: 0 with nothing answered, 1 with every pair answered. */
        val progress: Float get() = if (totalPairs == 0) 1f else (totalPairs - pairsLeft).toFloat() / totalPairs
    }
}
