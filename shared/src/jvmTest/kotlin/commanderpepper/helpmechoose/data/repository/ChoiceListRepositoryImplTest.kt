package commanderpepper.helpmechoose.data.repository

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import commanderpepper.helpmechoose.data.local.HMCLists
import commanderpepper.helpmechoose.data.local.HMCListsValues
import commanderpepper.helpmechoose.data.local.Relation
import commanderpepper.helpmechoose.data.local.HMCListDatabase
import commanderpepper.helpmechoose.domain.model.Answer
import commanderpepper.helpmechoose.domain.model.ChoiceList
import commanderpepper.helpmechoose.domain.model.Comparison
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test

class ChoiceListRepositoryImplTest {

    private lateinit var database: HMCListDatabase
    private lateinit var repository: ChoiceListRepositoryImpl

    private val drinks = ChoiceList(id = "1", name = "Drinks")

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder<HMCListDatabase>()
            .setDriver(BundledSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.IO)
            .build()
        repository = ChoiceListRepositoryImpl(database.hmcDao())
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun savedListComesBackWithItsComparisons() = runTest {
        val comparisons = listOf(
            Comparison("Coffee", "Juice", answer = null),
            Comparison("Coffee", "Tea", answer = null),
            Comparison("Juice", "Tea", answer = null)
        )

        repository.saveNewList(drinks, comparisons)

        assertEquals(listOf(drinks), repository.observeLists().first())
        assertEquals(drinks, repository.observeList("1").first())
        assertEquals(comparisons, repository.observeComparisons("1").first())
    }

    @Test
    fun answersMapBothWays() = runTest {
        repository.saveNewList(drinks, listOf(Comparison("A", "B", null), Comparison("A", "C", null), Comparison("B", "C", null)))

        repository.saveAnswer("1", Comparison("A", "B", Answer.FIRST))
        repository.saveAnswer("1", Comparison("A", "C", Answer.SECOND))
        repository.saveAnswer("1", Comparison("B", "C", Answer.NEITHER))

        assertEquals(
            listOf(Answer.FIRST, Answer.SECOND, Answer.NEITHER),
            repository.observeComparisons("1").first().map { it.answer }
        )
        // Stored the way older versions of the app expect
        assertEquals(
            listOf(Relation.GREATER, Relation.LESS, Relation.EQUAL),
            database.hmcDao().getHMCListsValues("1").first().map { it.relation }
        )
    }

    @Test
    fun clearingAnswersResetsOnlyThatList() = runTest {
        repository.saveNewList(drinks, listOf(Comparison("A", "B", Answer.FIRST), Comparison("A", "C", Answer.NEITHER)))
        repository.saveNewList(ChoiceList("2", "Snacks"), listOf(Comparison("X", "Y", Answer.SECOND)))

        repository.clearAnswers("1")

        assertEquals(listOf<Answer?>(null, null), repository.observeComparisons("1").first().map { it.answer })
        assertEquals(listOf(Relation.UNANSWERED, Relation.UNANSWERED), database.hmcDao().getHMCListsValues("1").first().map { it.relation })
        assertEquals(listOf(Answer.SECOND), repository.observeComparisons("2").first().map { it.answer })
    }

    @Test
    fun newPairsAreStoredAsUnanswered() = runTest {
        repository.saveNewList(drinks, listOf(Comparison("Coffee", "Tea", answer = null)))

        assertEquals(
            Relation.UNANSWERED,
            database.hmcDao().getHMCListsValues("1").first().single().relation
        )
    }

    @Test
    fun legacyEqualReadsAsNeither() = runTest {
        // Lists made before this change stored unanswered pairs as "equal"
        val dao = database.hmcDao()
        dao.insertList(HMCLists("1", "Old list"))
        dao.insertValue(HMCListsValues("1", "Coffee", "Tea", Relation.EQUAL))

        assertEquals(Answer.NEITHER, repository.observeComparisons("1").first().single().answer)
    }

    @Test
    fun comparisonsComeInFirstThenSecondOrder() = runTest {
        // Saved out of order on purpose
        repository.saveNewList(
            drinks,
            listOf(Comparison("Tea", "Water", null), Comparison("Coffee", "Tea", null), Comparison("Coffee", "Juice", null))
        )

        assertEquals(
            listOf("Coffee" to "Juice", "Coffee" to "Tea", "Tea" to "Water"),
            repository.observeComparisons("1").first().map { it.first to it.second }
        )
    }

    @Test
    fun allComparisonsAreGroupedByListInFirstThenSecondOrder() = runTest {
        // Saved out of order on purpose
        repository.saveNewList(
            drinks,
            listOf(Comparison("Tea", "Water", Answer.FIRST), Comparison("Coffee", "Tea", null))
        )
        repository.saveNewList(ChoiceList("2", "Snacks"), listOf(Comparison("Chips", "Nuts", Answer.SECOND)))

        assertEquals(
            mapOf(
                "1" to listOf(Comparison("Coffee", "Tea", null), Comparison("Tea", "Water", Answer.FIRST)),
                "2" to listOf(Comparison("Chips", "Nuts", Answer.SECOND))
            ),
            repository.observeAllComparisons().first()
        )
    }

    @Test
    fun newListIsSavedWhollyOrNotAtAll() = runTest {
        val dao = database.hmcDao()
        // The second row points at a list that doesn't exist, so its foreign key fails partway through
        try {
            dao.insertListWithValues(
                HMCLists("1", "Drinks"),
                listOf(
                    HMCListsValues("1", "Coffee", "Tea", Relation.UNANSWERED),
                    HMCListsValues("missing", "Juice", "Tea", Relation.UNANSWERED)
                )
            )
            fail("Expected the insert to fail")
        } catch (expected: Exception) {
            // The foreign key violation
        }

        // Nothing from the failed save was kept: not the list, not its first pair
        assertTrue(repository.observeLists().first().isEmpty())
        assertTrue(repository.observeComparisons("1").first().isEmpty())
    }

    @Test
    fun deletingAListDeletesItsComparisons() = runTest {
        repository.saveNewList(drinks, listOf(Comparison("Coffee", "Tea", null)))
        repository.saveNewList(ChoiceList("2", "Snacks"), listOf(Comparison("Chips", "Nuts", null)))

        repository.deleteList("1")

        assertNull(repository.observeList("1").first())
        assertTrue(repository.observeComparisons("1").first().isEmpty())
        // The other list is untouched
        assertEquals(listOf(ChoiceList("2", "Snacks")), repository.observeLists().first())
        assertEquals(1, repository.observeComparisons("2").first().size)
    }

    @Test
    fun answeringReplacesTheEarlierAnswer() = runTest {
        repository.saveNewList(drinks, listOf(Comparison("Coffee", "Tea", null)))

        repository.saveAnswer("1", Comparison("Coffee", "Tea", Answer.FIRST))
        repository.saveAnswer("1", Comparison("Coffee", "Tea", Answer.SECOND))

        assertEquals(
            listOf(Comparison("Coffee", "Tea", Answer.SECOND)),
            repository.observeComparisons("1").first()
        )
    }
}
