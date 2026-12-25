package commanderpepper.helpmechoose.domain.usecase

import commanderpepper.helpmechoose.domain.FakeChoiceListRepository
import commanderpepper.helpmechoose.domain.model.Answer
import commanderpepper.helpmechoose.domain.model.ChoiceList
import commanderpepper.helpmechoose.domain.model.Comparison
import commanderpepper.helpmechoose.domain.model.RankedItem
import commanderpepper.helpmechoose.domain.model.RankedList
import commanderpepper.helpmechoose.domain.model.SortProgress
import commanderpepper.helpmechoose.domain.model.Trophy
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ObserveRankedListsUseCaseTest {

    private val repository = FakeChoiceListRepository()
    private val observeRankedLists = ObserveRankedListsUseCase(repository)

    @Test
    fun `no lists emits an empty list`() = runTest {
        assertTrue(observeRankedLists().first().isEmpty())
    }

    @Test
    fun `each list is ranked from its own pairs only`() = runTest {
        repository.saveNewList(ChoiceList("1", "Drinks"), listOf(Comparison("Coffee", "Tea", Answer.SECOND)))
        repository.saveNewList(ChoiceList("2", "Snacks"), listOf(Comparison("Chips", "Nuts", Answer.FIRST)))

        assertEquals(
            listOf(
                RankedList(
                    ChoiceList("1", "Drinks"),
                    listOf(RankedItem("Tea", 1, Trophy.GOLD), RankedItem("Coffee", -1, Trophy.SILVER)),
                    SortProgress(answered = 1, total = 1)
                ),
                RankedList(
                    ChoiceList("2", "Snacks"),
                    listOf(RankedItem("Chips", 1, Trophy.GOLD), RankedItem("Nuts", -1, Trophy.SILVER)),
                    SortProgress(answered = 1, total = 1)
                )
            ),
            observeRankedLists().first()
        )
    }

    @Test
    fun `a list with no pairs has no items`() = runTest {
        repository.saveNewList(ChoiceList("1", "Empty"), emptyList())

        assertEquals(listOf(RankedList(ChoiceList("1", "Empty"), emptyList())), observeRankedLists().first())
    }

    @Test
    fun `ranking updates after an answer and a list goes after it is deleted`() = runTest {
        val pair = Comparison("Coffee", "Tea", null)
        repository.saveNewList(ChoiceList("1", "Drinks"), listOf(pair))
        repository.saveNewList(ChoiceList("2", "Snacks"), listOf(Comparison("Chips", "Nuts", null)))

        repository.saveAnswer("1", pair.copy(answer = Answer.FIRST))
        assertEquals(
            listOf(RankedItem("Coffee", 1, Trophy.GOLD), RankedItem("Tea", -1, Trophy.SILVER)),
            observeRankedLists().first().first { it.list.id == "1" }.items
        )

        repository.deleteList("1")
        assertEquals(listOf("2"), observeRankedLists().first().map { it.list.id })
    }
}
