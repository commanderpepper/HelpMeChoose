package commanderpepper.helpmechoose.domain.usecase

import commanderpepper.helpmechoose.domain.FakeChoiceListRepository
import commanderpepper.helpmechoose.domain.model.Answer
import commanderpepper.helpmechoose.domain.model.ChoiceList
import commanderpepper.helpmechoose.domain.model.Comparison
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The use cases that pass one action straight to the repository: observe lists, answer, delete. */
class ListActionUseCasesTest {

    private val repository = FakeChoiceListRepository()

    @Test
    fun `observe lists emits saved lists`() = runTest {
        repository.saveNewList(ChoiceList("1", "Drinks"), emptyList())
        repository.saveNewList(ChoiceList("2", "Snacks"), emptyList())

        assertEquals(
            listOf(ChoiceList("1", "Drinks"), ChoiceList("2", "Snacks")),
            ObserveListsUseCase(repository)().first()
        )
    }

    @Test
    fun `answering saves the answer on the pair, replacing an earlier one`() = runTest {
        val pair = Comparison("Coffee", "Tea", null)
        repository.saveNewList(ChoiceList("1", "Drinks"), listOf(pair))
        val answer = AnswerComparisonUseCase(repository)

        answer("1", pair, Answer.FIRST)
        answer("1", pair, Answer.NEITHER)

        assertEquals(listOf(Comparison("Coffee", "Tea", Answer.NEITHER)), repository.storedComparisons("1"))
    }

    @Test
    fun `deleting removes the list and its pairs only`() = runTest {
        repository.saveNewList(ChoiceList("1", "Drinks"), listOf(Comparison("Coffee", "Tea", null)))
        repository.saveNewList(ChoiceList("2", "Snacks"), listOf(Comparison("Chips", "Nuts", null)))

        DeleteListUseCase(repository)("1")

        assertEquals(listOf(ChoiceList("2", "Snacks")), repository.storedLists)
        assertTrue(repository.storedComparisons("1").isEmpty())
        assertEquals(1, repository.storedComparisons("2").size)
    }
}
