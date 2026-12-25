package commanderpepper.helpmechoose.domain.usecase

import commanderpepper.helpmechoose.domain.model.Comparison
import commanderpepper.helpmechoose.domain.model.SortMode
import commanderpepper.helpmechoose.domain.repository.ChoiceListRepository
import kotlinx.coroutines.flow.first

/**
 * The pairs a sort should ask, in a fixed order. Read once, so answering them doesn't change the
 * list being worked through.
 */
class GetComparisonsToAskUseCase(private val repository: ChoiceListRepository) {
    suspend operator fun invoke(listId: String, mode: SortMode): List<Comparison> {
        val comparisons = repository.observeComparisons(listId).first()
        return when (mode) {
            SortMode.START_OVER -> comparisons
            SortMode.RESUME -> comparisons.filter { it.answer == null }
        }
    }
}
