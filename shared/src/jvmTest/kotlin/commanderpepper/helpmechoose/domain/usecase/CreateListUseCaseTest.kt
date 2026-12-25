package commanderpepper.helpmechoose.domain.usecase

import commanderpepper.helpmechoose.domain.FakeChoiceListRepository
import commanderpepper.helpmechoose.domain.model.ChoiceList
import commanderpepper.helpmechoose.domain.model.Comparison
import commanderpepper.helpmechoose.domain.model.ListProblem
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CreateListUseCaseTest {

    private val repository = FakeChoiceListRepository()
    private val createList = CreateListUseCase(repository, newId = { "new-id" })

    @Test
    fun `a valid list is saved with every pair unanswered`() = runTest {
        val result = createList("Snacks", listOf("Chips", "Cookies", "Pretzels"))

        assertEquals(CreateListResult.Created("new-id"), result)
        assertEquals(listOf(ChoiceList("new-id", "Snacks")), repository.storedLists)
        assertEquals(
            listOf(
                Comparison("Chips", "Cookies", null),
                Comparison("Chips", "Pretzels", null),
                Comparison("Cookies", "Pretzels", null)
            ),
            repository.storedComparisons("new-id")
        )
    }

    @Test
    fun `n items make n times n-1 over 2 pairs, first item always added earlier`() = runTest {
        val items = listOf("E", "D", "C", "B", "A")

        createList("Letters", items)

        val pairs = repository.storedComparisons("new-id")
        assertEquals(10, pairs.size)
        assertTrue(pairs.all { items.indexOf(it.first) < items.indexOf(it.second) })
    }

    @Test
    fun `no name and no items`() = runTest {
        assertInvalid(ListProblem.NO_NAME_AND_NO_ITEMS, name = "", items = emptyList())
    }

    @Test
    fun `no name`() = runTest {
        assertInvalid(ListProblem.NO_NAME, name = "", items = listOf("Chips", "Cookies"))
    }

    @Test
    fun `no items`() = runTest {
        assertInvalid(ListProblem.NO_ITEMS, name = "Snacks", items = emptyList())
    }

    @Test
    fun `only one item`() = runTest {
        assertInvalid(ListProblem.ONLY_ONE_ITEM, name = "Snacks", items = listOf("Chips"))
    }

    @Test
    fun `the same item twice, ignoring case and spaces`() = runTest {
        assertInvalid(ListProblem.DUPLICATE_ITEMS, name = "Drinks", items = listOf("Tea", "Coffee", " tea "))
    }

    @Test
    fun `name and items are trimmed and blank items dropped before checking and saving`() = runTest {
        val result = createList("  Snacks ", listOf(" Chips", "", "   ", "Cookies  "))

        assertEquals(CreateListResult.Created("new-id"), result)
        assertEquals(listOf(ChoiceList("new-id", "Snacks")), repository.storedLists)
        assertEquals(listOf(Comparison("Chips", "Cookies", null)), repository.storedComparisons("new-id"))
    }

    @Test
    fun `a blank name counts as no name`() = runTest {
        assertInvalid(ListProblem.NO_NAME, name = "   ", items = listOf("Chips", "Cookies"))
    }

    @Test
    fun `blank items don't count towards the two needed`() = runTest {
        assertInvalid(ListProblem.ONLY_ONE_ITEM, name = "Snacks", items = listOf("Chips", " "))
    }

    private suspend fun assertInvalid(problem: ListProblem, name: String, items: List<String>) {
        assertEquals(CreateListResult.Invalid(problem), createList(name, items))
        // Nothing saved
        assertTrue(repository.storedLists.isEmpty())
    }
}
