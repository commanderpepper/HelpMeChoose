package commanderpepper.helpmechoose.ui

import commanderpepper.helpmechoose.database.HMCListDataSource
import commanderpepper.helpmechoose.database.model.HMCLists
import commanderpepper.helpmechoose.database.model.HMCListsValues
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/**
 * In-memory [HMCListDataSource] that behaves like the Room implementation:
 * inserts replace rows with the same key, deleting a list deletes its values,
 * and values come back ordered by key1, key2.
 */
class FakeHMCListDataSource : HMCListDataSource {

    private val lists = MutableStateFlow<List<HMCLists>>(emptyList())
    private val values = MutableStateFlow<List<HMCListsValues>>(emptyList())

    /** All stored values, for assertions. */
    val storedValues: List<HMCListsValues> get() = values.value

    /** All stored lists, for assertions. */
    val storedLists: List<HMCLists> get() = lists.value

    override fun getHMCLists(): Flow<List<HMCLists>> = lists

    override suspend fun saveHMCList(hmcList: HMCLists) {
        lists.update { current -> current.filterNot { it.id == hmcList.id } + hmcList }
    }

    override suspend fun deleteHMCList(id: String) {
        lists.update { current -> current.filterNot { it.id == id } }
        values.update { current -> current.filterNot { it.id == id } }
    }

    override fun getHMCList(id: String): Flow<HMCLists?> =
        lists.map { current -> current.firstOrNull { it.id == id } }

    override suspend fun insertValue(hmcListsValues: HMCListsValues) {
        values.update { current ->
            current.filterNot {
                it.id == hmcListsValues.id &&
                    it.key1 == hmcListsValues.key1 &&
                    it.key2 == hmcListsValues.key2
            } + hmcListsValues
        }
    }

    override fun getHMCListsValues(id: String): Flow<List<HMCListsValues>> =
        values.map { current ->
            current.filter { it.id == id }.sortedWith(compareBy({ it.key1 }, { it.key2 }))
        }

    override fun getListOfKeyOneValues(id: String): Flow<List<String>> =
        getHMCListsValues(id).map { list -> list.map { it.key1 } }

    override fun getListOfKeyTwoValues(id: String): Flow<List<String>> =
        getHMCListsValues(id).map { list -> list.map { it.key2 } }
}
