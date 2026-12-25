package commanderpepper.helpmechoose.domain.usecase

import commanderpepper.helpmechoose.domain.model.RankedList
import commanderpepper.helpmechoose.domain.model.SortProgress
import commanderpepper.helpmechoose.domain.ranking.rankItems
import commanderpepper.helpmechoose.domain.repository.ChoiceListRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** A list with its items ranked, updated after every answer. Emits null if the list doesn't exist. */
class ObserveRankedListUseCase(private val repository: ChoiceListRepository) {
    operator fun invoke(listId: String): Flow<RankedList?> =
        combine(
            repository.observeList(listId),
            repository.observeComparisons(listId)
        ) { list, comparisons ->
            list?.let { RankedList(list = it, items = rankItems(comparisons), progress = SortProgress.of(comparisons)) }
        }
}
