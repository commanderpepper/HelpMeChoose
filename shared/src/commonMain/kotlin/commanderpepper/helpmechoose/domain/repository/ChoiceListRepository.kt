package commanderpepper.helpmechoose.domain.repository

import commanderpepper.helpmechoose.domain.model.ChoiceList
import commanderpepper.helpmechoose.domain.model.Comparison
import kotlinx.coroutines.flow.Flow

/**
 * Stores and loads lists and their comparisons. It only stores what it's given: which pairs a list
 * has and what makes a list valid are decided by the use cases.
 */
interface ChoiceListRepository {

    fun observeLists(): Flow<List<ChoiceList>>

    /** Emits null if there's no list with this id, or once it's deleted. */
    fun observeList(id: String): Flow<ChoiceList?>

    /** A list's comparisons, always in the same order: by first item, then second. */
    fun observeComparisons(listId: String): Flow<List<Comparison>>

    /** Every list's comparisons by list id, each list's in the same order as [observeComparisons]. */
    fun observeAllComparisons(): Flow<Map<String, List<Comparison>>>

    /** Saves a new list and all its comparisons in one transaction: all of it or none of it. */
    suspend fun saveNewList(list: ChoiceList, comparisons: List<Comparison>)

    /** Renames a list and replaces all its comparisons in one transaction: all of it or none of it. */
    suspend fun saveEditedList(list: ChoiceList, comparisons: List<Comparison>)

    /** Saves the answer of one comparison, replacing any earlier answer. */
    suspend fun saveAnswer(listId: String, comparison: Comparison)

    /** Marks every pair of a list as not answered yet. */
    suspend fun clearAnswers(listId: String)

    /** Deletes a list and its comparisons. */
    suspend fun deleteList(id: String)
}
