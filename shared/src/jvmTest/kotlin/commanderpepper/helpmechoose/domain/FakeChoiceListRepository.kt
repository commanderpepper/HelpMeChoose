package commanderpepper.helpmechoose.domain

import commanderpepper.helpmechoose.domain.model.ChoiceList
import commanderpepper.helpmechoose.domain.model.Comparison
import commanderpepper.helpmechoose.domain.repository.ChoiceListRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/**
 * In-memory [ChoiceListRepository] that behaves like the Room one: comparisons come back ordered by
 * first then second item, saving a pair again replaces it, and deleting a list deletes its pairs.
 */
class FakeChoiceListRepository : ChoiceListRepository {

    private val lists = MutableStateFlow<List<ChoiceList>>(emptyList())
    // listId to comparison
    private val comparisons = MutableStateFlow<List<Pair<String, Comparison>>>(emptyList())

    val storedLists: List<ChoiceList> get() = lists.value

    fun storedComparisons(listId: String): List<Comparison> =
        comparisons.value.filter { it.first == listId }.map { it.second }.sortedForRepository()

    override fun observeLists(): Flow<List<ChoiceList>> = lists

    override fun observeList(id: String): Flow<ChoiceList?> =
        lists.map { current -> current.firstOrNull { it.id == id } }

    override fun observeComparisons(listId: String): Flow<List<Comparison>> =
        comparisons.map { current ->
            current.filter { it.first == listId }.map { it.second }.sortedForRepository()
        }

    override fun observeAllComparisons(): Flow<Map<String, List<Comparison>>> =
        comparisons.map { current ->
            current.groupBy({ it.first }, { it.second }).mapValues { (_, pairs) -> pairs.sortedForRepository() }
        }

    override suspend fun saveNewList(list: ChoiceList, comparisons: List<Comparison>) {
        lists.update { current -> current.filterNot { it.id == list.id } + list }
        comparisons.forEach { saveAnswer(list.id, it) }
    }

    override suspend fun saveEditedList(list: ChoiceList, comparisons: List<Comparison>) {
        lists.update { current -> current.map { if (it.id == list.id) list else it } }
        this.comparisons.update { current -> current.filterNot { it.first == list.id } + comparisons.map { list.id to it } }
    }

    override suspend fun saveAnswer(listId: String, comparison: Comparison) {
        comparisons.update { current ->
            current.filterNot { (id, stored) ->
                id == listId && stored.first == comparison.first && stored.second == comparison.second
            } + (listId to comparison)
        }
    }

    override suspend fun clearAnswers(listId: String) {
        comparisons.update { current ->
            current.map { (id, stored) -> if (id == listId) id to stored.copy(answer = null) else id to stored }
        }
    }

    override suspend fun deleteList(id: String) {
        lists.update { current -> current.filterNot { it.id == id } }
        comparisons.update { current -> current.filterNot { it.first == id } }
    }

    private fun List<Comparison>.sortedForRepository() =
        sortedWith(compareBy({ it.first }, { it.second }))
}
