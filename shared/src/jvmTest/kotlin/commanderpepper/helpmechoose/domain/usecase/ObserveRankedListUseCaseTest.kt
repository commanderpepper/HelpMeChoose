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
import org.junit.Assert.assertNull
import org.junit.Test

class ObserveRankedListUseCaseTest {

    private val repository = FakeChoiceListRepository()
    private val observeRankedList = ObserveRankedListUseCase(repository)
    private val drinks = ChoiceList("1", "Drinks")

    @Test
    fun `ranks the list's items`() = runTest {
        repository.saveNewList(drinks, listOf(Comparison("Coffee", "Tea", Answer.SECOND)))

        assertEquals(
            RankedList(
                drinks,
                listOf(RankedItem("Tea", 1, Trophy.GOLD), RankedItem("Coffee", -1, Trophy.SILVER)),
                SortProgress(answered = 1, total = 1)
            ),
            observeRankedList("1").first()
        )
    }

    @Test
    fun `updates after an answer`() = runTest {
        repository.saveNewList(drinks, listOf(Comparison("Coffee", "Tea", null)))
        val flow = observeRankedList("1")
        assertEquals(listOf(0, 0), flow.first()!!.items.map { it.points })

        repository.saveAnswer("1", Comparison("Coffee", "Tea", Answer.FIRST))

        assertEquals(listOf("Coffee" to 1, "Tea" to -1), flow.first()!!.items.map { it.name to it.points })
    }

    @Test
    fun `an unknown list emits null`() = runTest {
        assertNull(observeRankedList("missing").first())
    }
}
