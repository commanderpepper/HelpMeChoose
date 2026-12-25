package commanderpepper.helpmechoose.domain.usecase

import commanderpepper.helpmechoose.domain.model.SortMode
import commanderpepper.helpmechoose.domain.model.SortSession
import commanderpepper.helpmechoose.domain.repository.ChoiceListRepository
import kotlinx.coroutines.flow.first

/**
 * Sets up a sort: the pairs it starts from and the pairs to ask, in a fixed order. Read once, so
 * answering them doesn't change the list being worked through.
 */
class StartSortUseCase(private val repository: ChoiceListRepository) {
    suspend operator fun invoke(listId: String, mode: SortMode): SortSession {
        val comparisons = repository.observeComparisons(listId).first()
        return when (mode) {
            SortMode.START_OVER -> SortSession(
                pairs = comparisons.map { it.copy(answer = null) },
                toAsk = comparisons
            )

            SortMode.RESUME -> SortSession(
                pairs = comparisons,
                toAsk = comparisons.filter { it.answer == null }
            )
        }
    }
}

/** Marks every pair of a list as not answered yet. Starting over calls it before saving the first new answer. */
class ClearAnswersUseCase(private val repository: ChoiceListRepository) {
    suspend operator fun invoke(listId: String) {
        repository.clearAnswers(listId)
    }
}
