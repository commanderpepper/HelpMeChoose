package commanderpepper.helpmechoose.database.room

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import commanderpepper.helpmechoose.database.model.HMCLists
import commanderpepper.helpmechoose.database.model.HMCListsValues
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
     * Retrieve all HMC Lists Value pairs that match the id given
     */
    // Sorting steps through these pairs by index, so the order must be stable
    @Query("SELECT * FROM HMCListsValues WHERE listid = :id ORDER BY key1, key2")
    fun getHMCListsValues(id: String): Flow<List<HMCListsValues>>

    /**
     * Retrieve a list of items for key 1
     */
    @Query("SELECT key1 FROM HMCListsValues WHERE listid = :id")
    fun getListOfKey1(id: String): Flow<List<String>>

    /**
     * Retrieve a list of items for key 2
     */
    @Query("SELECT key2 FROM HMCListsValues WHERE listid = :id")
    fun getListOfKey2(id: String): Flow<List<String>>
}