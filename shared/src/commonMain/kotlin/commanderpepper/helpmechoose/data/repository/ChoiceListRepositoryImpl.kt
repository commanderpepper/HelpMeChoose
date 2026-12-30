package commanderpepper.helpmechoose.data.repository

import commanderpepper.helpmechoose.data.local.HMCListDAO
import commanderpepper.helpmechoose.domain.model.ChoiceList
import commanderpepper.helpmechoose.domain.model.Comparison
import commanderpepper.helpmechoose.domain.repository.ChoiceListRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** [ChoiceListRepository] backed by Room. Room's calls are main-safe, so no dispatcher switching here. */
class ChoiceListRepositoryImpl(private val dao: HMCListDAO) : ChoiceListRepository {

    override fun observeLists(): Flow<List<ChoiceList>> =
        dao.getHMCLists().map { lists -> lists.map { it.toDomain() } }

    override fun observeList(id: String): Flow<ChoiceList?> =
        dao.getHMCListById(id).map { it?.toDomain() }

    override fun observeComparisons(listId: String): Flow<List<Comparison>> =
        dao.getHMCListsValues(listId).map { values -> values.map { it.toDomain() } }

    // groupBy keeps each list's pairs in the DAO's key order
    override fun observeAllComparisons(): Flow<Map<String, List<Comparison>>> =
        dao.getAllHMCListsValues().map { values ->
            values.groupBy(keySelector = { it.id }, valueTransform = { it.toDomain() })
        }

    override suspend fun saveNewList(list: ChoiceList, comparisons: List<Comparison>) {
        dao.insertListWithValues(list.toEntity(), comparisons.map { it.toEntity(list.id) })
    }

    override suspend fun saveEditedList(list: ChoiceList, comparisons: List<Comparison>) {
        dao.replaceList(list.id, list.name, comparisons.map { it.toEntity(list.id) })
    }

    override suspend fun saveAnswer(listId: String, comparison: Comparison) {
        dao.insertValue(comparison.toEntity(listId))
    }

    override suspend fun clearAnswers(listId: String) {
        dao.clearAnswers(listId)
    }

    override suspend fun deleteList(id: String) {
        dao.deleteHMCListById(id)
    }
}
