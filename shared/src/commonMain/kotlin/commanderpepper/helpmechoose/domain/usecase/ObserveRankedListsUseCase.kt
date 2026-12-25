package commanderpepper.helpmechoose.domain.usecase

import commanderpepper.helpmechoose.domain.model.RankedList
import commanderpepper.helpmechoose.domain.model.SortProgress
import commanderpepper.helpmechoose.domain.ranking.rankItems
import commanderpepper.helpmechoose.domain.repository.ChoiceListRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** Every list with its items ranked, updated whenever a list is added, deleted or sorted. */
class ObserveRankedListsUseCase(private val repository: ChoiceListRepository) {
    operator fun invoke(): Flow<List<RankedList>> =
        combine(
            repository.observeLists(),
            repository.observeAllComparisons()
        ) { lists, comparisonsByList ->
            lists.map { list ->
                val comparisons = comparisonsByList[list.id].orEmpty()
                RankedList(list = list, items = rankItems(comparisons), progress = SortProgress.of(comparisons))
            }
        }
}
