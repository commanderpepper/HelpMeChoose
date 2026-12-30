package commanderpepper.helpmechoose.data.local

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import app.cash.turbine.test
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert
import org.junit.Before
import org.junit.Test

class HMCListDAOTest {
    private lateinit var hmcListDAO: HMCListDAO
    private lateinit var hmcListDatabase: HMCListDatabase

    @Before
    fun setUp(){
        hmcListDatabase = Room.inMemoryDatabaseBuilder<HMCListDatabase>()
            .setDriver(BundledSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.IO)
            .build()
        hmcListDAO = hmcListDatabase.hmcDao()
    }

    @After
    fun close(){
        hmcListDatabase.close()
    }

    @Test
    fun makeMultipleListsGetMultipleLists() = runTest {
        hmcListDAO.insertList(
            HMCLists("1", "List One")
        )
        hmcListDAO.insertList(
            HMCLists("2", "List Two")
        )
        hmcListDAO.insertList(
            HMCLists("3", "List Three")
        )
        val hmclistflow = hmcListDAO.getHMCLists()
        hmclistflow.test {
            val hmcList = awaitItem()
            Assert.assertTrue(hmcList.isNotEmpty())
            Assert.assertEquals(3, hmcList.size)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun makeOneListGetOneList() = runTest {
        val hmcLists = HMCLists("1", "List One")
        hmcListDAO.insertList(hmcLists)
        val hmcListFromDBFlow = hmcListDAO.getHMCListById("1")
        hmcListFromDBFlow.test {
            val hmcListsFromDb = awaitItem()
            Assert.assertNotNull(hmcListsFromDb)
            Assert.assertEquals("List One", hmcListsFromDb!!.name)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun makeOneListModifyListGetOneListModified() = runTest {
        val hmcLists = HMCLists("1", "List One")
        hmcListDAO.insertList(hmcLists)

        val hmcListFromDBBeforeModification = hmcListDAO.getHMCListById("1").first()
        Assert.assertNotNull(hmcListFromDBBeforeModification)
        hmcListDAO.insertList(hmcListFromDBBeforeModification!!.copy(name = "List One Modified"))

        val hmcListFromDBFlow = hmcListDAO.getHMCListById("1")
        hmcListFromDBFlow.test {
            val hmcListsFromDb = awaitItem()
            Assert.assertNotNull(hmcListsFromDb)
            Assert.assertEquals("List One Modified", hmcListsFromDb!!.name)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun makeOneListInsertValuesCheckForValues() = runTest {
        val hmcListId = "1"
        val hmcLists = HMCLists(hmcListId, "List One")
        hmcListDAO.insertList(hmcLists)

        val hmcListValueOne = HMCListsValues(id = hmcListId, key1 = "Key One", key2 = "Key Two", Relation.GREATER)
        val hmcListValueTwo = HMCListsValues(id = hmcListId, key1 = "Key One Alt", key2 = "Key Two Alt", Relation.LESS)
        hmcListDAO.insertValue(hmcListValueOne)
        hmcListDAO.insertValue(hmcListValueTwo)

        val keyOne = hmcListDAO.getHMCListsValues(hmcListId)
        keyOne.test {
            val hmcListValueFromDb = this.awaitItem()
            Assert.assertTrue(hmcListValueFromDb.isNotEmpty())
            Assert.assertEquals(2, hmcListValueFromDb.size)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun allValuesComeGroupedByListInKeyOrder() = runTest {
        hmcListDAO.insertList(HMCLists("2", "List Two"))
        hmcListDAO.insertList(HMCLists("1", "List One"))
        // Inserted out of order on purpose
        hmcListDAO.insertValue(HMCListsValues(id = "2", key1 = "B", key2 = "C", Relation.EQUAL))
        hmcListDAO.insertValue(HMCListsValues(id = "1", key1 = "B", key2 = "C", Relation.LESS))
        hmcListDAO.insertValue(HMCListsValues(id = "2", key1 = "A", key2 = "B", Relation.GREATER))
        hmcListDAO.insertValue(HMCListsValues(id = "1", key1 = "A", key2 = "C", Relation.GREATER))

        hmcListDAO.getAllHMCListsValues().test {
            val values = awaitItem()
            Assert.assertEquals(
                listOf("1" to "A", "1" to "B", "2" to "A", "2" to "B"),
                values.map { it.id to it.key1 }
            )
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun makeOneListInsertListDeleteListCheckForNoLists() = runTest {
        val hmcListId = "1"
        val hmcLists = HMCLists(hmcListId, "List One")
        hmcListDAO.insertList(hmcLists)

        hmcListDAO.deleteHMCListById(hmcListId)

        val hmcListsFlow = hmcListDAO.getHMCLists()
        hmcListsFlow.test {
            val list = awaitItem()
            Assert.assertTrue(list.isEmpty())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun replaceListRenamesTheListAndReplacesItsPairsWithoutTouchingOtherLists() = runTest {
        hmcListDAO.insertListWithValues(
            HMCLists("1", "Drinks"),
            listOf(
                HMCListsValues("1", "Coffee", "Tea", Relation.GREATER),
                HMCListsValues("1", "Coffee", "Juice", Relation.LESS)
            )
        )
        hmcListDAO.insertListWithValues(HMCLists("2", "Pets"), listOf(HMCListsValues("2", "Cat", "Dog", Relation.EQUAL)))

        hmcListDAO.replaceList(
            "1",
            "Hot drinks",
            listOf(
                HMCListsValues("1", "Espresso", "Tea", Relation.GREATER),
                HMCListsValues("1", "Espresso", "Water", Relation.UNANSWERED)
            )
        )

        Assert.assertEquals("Hot drinks", hmcListDAO.getHMCListById("1").first()?.name)
        // The new pairs replace the old ones, and the rename didn't cascade into deleting them
        Assert.assertEquals(
            listOf(
                HMCListsValues("1", "Espresso", "Tea", Relation.GREATER),
                HMCListsValues("1", "Espresso", "Water", Relation.UNANSWERED)
            ),
            hmcListDAO.getHMCListsValues("1").first()
        )
        Assert.assertEquals(listOf(HMCListsValues("2", "Cat", "Dog", Relation.EQUAL)), hmcListDAO.getHMCListsValues("2").first())
    }
}
