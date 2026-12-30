package commanderpepper.helpmechoose.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface HMCListDAO {

    /**
     * Select all HMC Lists from the HMC Lists Names table
     *
     * @return all HMC lists
     */
    @Query("SELECT * FROM HMCListNames")
    fun getHMCLists(): Flow<List<HMCLists>>

    /**
     * Retrieve a single HMC Lists object using the id
     *
     * @return return a single HMC Lists object
     */
    @Query("SELECT * FROM HMCListNames WHERE hmclistid = :id")
    fun getHMCListById(id: String): Flow<HMCLists?>

    /**
     * Insert a HMC List into HMC List Names
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertList(hmcList: HMCLists)

    /**
     * Delete a HMC List from HMC Lists
     *
     * @return the number of tasks deleted. This should always be 1.
     */
    @Query("DELETE FROM HMCListNames WHERE hmclistid = :id")
    suspend fun deleteHMCListById(id: String): Int

    /**
     * Insert a HMC List Value row into HMCListsValues
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertValue(hmclistsvalues: HMCListsValues)

    /**
     * Insert several HMC List Value rows into HMCListsValues
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertValues(hmclistsvalues: List<HMCListsValues>)

    /**
     * Insert a HMC List and its value rows in one transaction: either all of it is saved or none of it
     */
    @Transaction
    suspend fun insertListWithValues(hmcList: HMCLists, hmclistsvalues: List<HMCListsValues>) {
        insertList(hmcList)
        insertValues(hmclistsvalues)
    }

    /**
     * Rename a list. An UPDATE rather than [insertList]: that one REPLACEs, which SQLite does by
     * deleting the row, and the cascade would delete the list's pairs with it
     */
    @Query("UPDATE HMCListNames SET name = :name WHERE hmclistid = :id")
    suspend fun renameList(id: String, name: String)

    /**
     * Delete every pair of a list, keeping the list itself
     */
    @Query("DELETE FROM HMCListsValues WHERE listid = :id")
    suspend fun deleteValues(id: String)

    /**
     * Rename a list and replace all its pairs in one transaction: either all of it is saved or none of it
     */
    @Transaction
    suspend fun replaceList(id: String, name: String, hmclistsvalues: List<HMCListsValues>) {
        renameList(id, name)
        deleteValues(id)
        insertValues(hmclistsvalues)
    }

    /**
     * Mark every pair of a list as not answered yet
     */
    @Query("UPDATE HMCListsValues SET value = 'unanswered' WHERE listid = :id")
    suspend fun clearAnswers(id: String)

    /**
     * Retrieve all HMC Lists Value pairs that match the id given, in a stable order (by key1, then key2):
     * sorting asks the pairs in this order, and tied items rank in it
     */
    @Query("SELECT * FROM HMCListsValues WHERE listid = :id ORDER BY key1, key2")
    fun getHMCListsValues(id: String): Flow<List<HMCListsValues>>

    /**
     * Retrieve the HMC Lists Value pairs of every list, grouped by list and in the same key order
     * as [getHMCListsValues], so tied items rank the same way on every screen
     */
    @Query("SELECT * FROM HMCListsValues ORDER BY listid, key1, key2")
    fun getAllHMCListsValues(): Flow<List<HMCListsValues>>
}