package commanderpepper.helpmechoose.domain.usecase

import commanderpepper.helpmechoose.domain.FakeChoiceListRepository
import commanderpepper.helpmechoose.domain.model.Answer
import commanderpepper.helpmechoose.domain.model.ChoiceList
import commanderpepper.helpmechoose.domain.model.Comparison
import commanderpepper.helpmechoose.domain.model.SortMode
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GetComparisonsToAskUseCaseTest {

    private val repository = FakeChoiceListRepository()
    private val getComparisonsToAsk = GetComparisonsToAskUseCase(repository)

    // Partly sorted: one pair answered, one answered "Neither", one not answered yet
    private val partlySorted = listOf(
        Comparison("Coffee", "Juice", Answer.SECOND),
        Comparison("Coffee", "Tea", Answer.NEITHER),
        Comparison("Juice", "Tea", null)
    )

    @Test
    fun `start over asks every pair, in order`() = runTest {
        repository.saveNewList(ChoiceList("1", "Drinks"), partlySorted.reversed())

        assertEquals(partlySorted, getComparisonsToAsk("1", SortMode.START_OVER))
    }

    @Test
    fun `resume asks only unanswered pairs`() = runTest {
        repository.saveNewList(ChoiceList("1", "Drinks"), partlySorted)

        assertEquals(listOf(Comparison("Juice", "Tea", null)), getComparisonsToAsk("1", SortMode.RESUME))
    }

    @Test
    fun `resume on a list made before unanswered was stored finds nothing to ask`() = runTest {
        // Older versions saved unanswered pairs as "equal", which reads as Neither
        repository.saveNewList(
            ChoiceList("1", "Old list"),
            listOf(Comparison("Coffee", "Tea", Answer.NEITHER), Comparison("Coffee", "Juice", Answer.NEITHER))
        )

        assertTrue(getComparisonsToAsk("1", SortMode.RESUME).isEmpty())
        assertEquals(2, getComparisonsToAsk("1", SortMode.START_OVER).size)
    }

    @Test
    fun `answering afterwards doesn't change the pairs already handed out`() = runTest {
        repository.saveNewList(ChoiceList("1", "Drinks"), partlySorted)
        val toAsk = getComparisonsToAsk("1", SortMode.RESUME)

        repository.saveAnswer("1", Comparison("Juice", "Tea", Answer.FIRST))

        assertEquals(listOf(Comparison("Juice", "Tea", null)), toAsk)
    }

    @Test
    fun `an unknown list has nothing to ask`() = runTest {
        assertTrue(getComparisonsToAsk("missing", SortMode.START_OVER).isEmpty())
    }
}
