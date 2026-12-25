package commanderpepper.helpmechoose.domain.usecase

import commanderpepper.helpmechoose.domain.FakeChoiceListRepository
import commanderpepper.helpmechoose.domain.model.Answer
import commanderpepper.helpmechoose.domain.model.ChoiceList
import commanderpepper.helpmechoose.domain.model.Comparison
import commanderpepper.helpmechoose.domain.model.SortMode
import commanderpepper.helpmechoose.domain.model.SortProgress
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StartSortUseCaseTest {

    private val repository = FakeChoiceListRepository()
    private val startSort = StartSortUseCase(repository)

    // Partly sorted: one pair answered, one answered "Neither", one not answered yet
    private val partlySorted = listOf(
        Comparison("Coffee", "Juice", Answer.SECOND),
        Comparison("Coffee", "Tea", Answer.NEITHER),
        Comparison("Juice", "Tea", null)
    )

    @Test
    fun `start over asks every pair, in order, starting from no answers`() = runTest {
        repository.saveNewList(ChoiceList("1", "Drinks"), partlySorted.reversed())

        val session = startSort("1", SortMode.START_OVER)

        assertEquals(partlySorted, session.toAsk)
        assertEquals(partlySorted.map { it.copy(answer = null) }, session.pairs)
    }

    @Test
    fun `start over doesn't clear the saved answers by itself`() = runTest {
        repository.saveNewList(ChoiceList("1", "Drinks"), partlySorted)

        startSort("1", SortMode.START_OVER)

        assertEquals(partlySorted, repository.storedComparisons("1"))
    }

    @Test
    fun `resume asks only unanswered pairs and keeps the answers so far`() = runTest {
        repository.saveNewList(ChoiceList("1", "Drinks"), partlySorted)

        val session = startSort("1", SortMode.RESUME)

        assertEquals(listOf(Comparison("Juice", "Tea", null)), session.toAsk)
        assertEquals(partlySorted, session.pairs)
    }

    @Test
    fun `resume on a list made before unanswered was stored finds nothing to ask`() = runTest {
        // Older versions saved unanswered pairs as "equal", which reads as Neither
        repository.saveNewList(
            ChoiceList("1", "Old list"),
            listOf(Comparison("Coffee", "Tea", Answer.NEITHER), Comparison("Coffee", "Juice", Answer.NEITHER))
        )

        assertTrue(startSort("1", SortMode.RESUME).toAsk.isEmpty())
        assertEquals(2, startSort("1", SortMode.START_OVER).toAsk.size)
    }

    @Test
    fun `answering afterwards doesn't change the pairs already handed out`() = runTest {
        repository.saveNewList(ChoiceList("1", "Drinks"), partlySorted)
        val toAsk = startSort("1", SortMode.RESUME).toAsk

        repository.saveAnswer("1", Comparison("Juice", "Tea", Answer.FIRST))

        assertEquals(listOf(Comparison("Juice", "Tea", null)), toAsk)
    }

    @Test
    fun `an unknown list has nothing to ask`() = runTest {
        assertTrue(startSort("missing", SortMode.START_OVER).toAsk.isEmpty())
    }

    @Test
    fun `clearing answers marks every pair of only that list as unanswered`() = runTest {
        repository.saveNewList(ChoiceList("1", "Drinks"), partlySorted)
        repository.saveNewList(ChoiceList("2", "Snacks"), listOf(Comparison("Chips", "Nuts", Answer.FIRST)))

        ClearAnswersUseCase(repository)("1")

        assertEquals(partlySorted.map { it.copy(answer = null) }, repository.storedComparisons("1"))
        assertEquals(listOf(Comparison("Chips", "Nuts", Answer.FIRST)), repository.storedComparisons("2"))
    }

    @Test
    fun `a list is partly sorted only with some pairs answered and some not`() {
        assertTrue(SortProgress.of(partlySorted).isPartlySorted)
        assertFalse(SortProgress.of(partlySorted.map { it.copy(answer = null) }).isPartlySorted)
        assertFalse(SortProgress.of(partlySorted.map { it.copy(answer = Answer.FIRST) }).isPartlySorted)
        assertEquals(SortProgress(answered = 2, total = 3), SortProgress.of(partlySorted))
    }
}
