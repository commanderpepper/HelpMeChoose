package commanderpepper.helpmechoose.domain.usecase

import commanderpepper.helpmechoose.domain.FakeChoiceListRepository
import commanderpepper.helpmechoose.domain.model.Answer
import commanderpepper.helpmechoose.domain.model.ChoiceList
import commanderpepper.helpmechoose.domain.model.Comparison
import commanderpepper.helpmechoose.domain.model.ListProblem
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class UpdateListUseCaseTest {

    private val repository = FakeChoiceListRepository()
    private val updateList = UpdateListUseCase(repository)

    // Coffee beat Tea, Juice beat Coffee, Tea and Juice: neither
    private val drinks = listOf(
        Comparison("Coffee", "Juice", Answer.SECOND),
        Comparison("Coffee", "Tea", Answer.FIRST),
        Comparison("Juice", "Tea", Answer.NEITHER)
    )

    @Before
    fun saveDrinks() = runTest {
        repository.saveNewList(ChoiceList(LIST_ID, "Drinks"), drinks)
    }

    private fun kept(vararg names: String) = names.map { EditedItem(original = it, text = it) }

    @Test
    fun `renaming the list keeps every answer`() = runTest {
        val result = updateList(LIST_ID, "  Hot drinks ", kept("Coffee", "Juice", "Tea"))

        assertEquals(UpdateListResult.Updated, result)
        assertEquals(listOf(ChoiceList(LIST_ID, "Hot drinks")), repository.storedLists)
        assertEquals(drinks, repository.storedComparisons(LIST_ID))
    }

    @Test
    fun `a renamed item keeps its answers whichever side of the pair it is on`() = runTest {
        updateList(LIST_ID, "Drinks", listOf(EditedItem("Coffee", "Espresso")) + kept("Juice", "Tea"))

        assertEquals(
            listOf(
                Comparison("Espresso", "Juice", Answer.SECOND),
                Comparison("Espresso", "Tea", Answer.FIRST),
                Comparison("Juice", "Tea", Answer.NEITHER)
            ),
            repository.storedComparisons(LIST_ID)
        )
    }

    @Test
    fun `two items swapping names swap their answers too`() = runTest {
        updateList(
            LIST_ID,
            "Drinks",
            listOf(EditedItem("Coffee", "Tea"), EditedItem("Tea", "Coffee"), EditedItem("Juice", "Juice"))
        )

        // The old Coffee (now Tea) still beat the old Tea (now Coffee), and lost to Juice
        assertEquals(
            listOf(
                Comparison("Juice", "Coffee", Answer.NEITHER),
                Comparison("Tea", "Coffee", Answer.FIRST),
                Comparison("Tea", "Juice", Answer.SECOND)
            ),
            repository.storedComparisons(LIST_ID)
        )
    }

    @Test
    fun `an added item gets an unanswered pair with every other item`() = runTest {
        updateList(LIST_ID, "Drinks", kept("Coffee", "Juice", "Tea") + EditedItem(null, " Water "))

        assertEquals(
            listOf(
                Comparison("Coffee", "Juice", Answer.SECOND),
                Comparison("Coffee", "Tea", Answer.FIRST),
                Comparison("Coffee", "Water", null),
                Comparison("Juice", "Tea", Answer.NEITHER),
                Comparison("Juice", "Water", null),
                Comparison("Tea", "Water", null)
            ),
            repository.storedComparisons(LIST_ID)
        )
    }

    @Test
    fun `a removed item takes its pairs with it`() = runTest {
        updateList(LIST_ID, "Drinks", kept("Coffee", "Juice"))

        assertEquals(listOf(Comparison("Coffee", "Juice", Answer.SECOND)), repository.storedComparisons(LIST_ID))
    }

    @Test
    fun `a blanked item counts as removed`() = runTest {
        updateList(LIST_ID, "Drinks", kept("Coffee", "Juice") + EditedItem("Tea", "  "))

        assertEquals(listOf(Comparison("Coffee", "Juice", Answer.SECOND)), repository.storedComparisons(LIST_ID))
    }

    @Test
    fun `an item renamed to a removed item's name keeps its own answers`() = runTest {
        updateList(LIST_ID, "Drinks", listOf(EditedItem("Coffee", "Tea")) + kept("Juice"))

        assertEquals(listOf(Comparison("Tea", "Juice", Answer.SECOND)), repository.storedComparisons(LIST_ID))
    }

    @Test
    fun `an invalid edit is refused and nothing changes`() = runTest {
        assertEquals(UpdateListResult.Invalid(ListProblem.ONLY_ONE_ITEM), updateList(LIST_ID, "Drinks", kept("Coffee")))
        assertEquals(
            UpdateListResult.Invalid(ListProblem.DUPLICATE_ITEMS),
            updateList(LIST_ID, "Drinks", kept("Coffee", "Tea") + EditedItem("Juice", "coffee"))
        )
        assertEquals(UpdateListResult.Invalid(ListProblem.NO_NAME), updateList(LIST_ID, " ", kept("Coffee", "Tea")))

        assertEquals(listOf(ChoiceList(LIST_ID, "Drinks")), repository.storedLists)
        assertEquals(drinks, repository.storedComparisons(LIST_ID))
    }

    @Test
    fun `editing a list that was deleted saves nothing`() = runTest {
        repository.deleteList(LIST_ID)

        assertEquals(UpdateListResult.Missing, updateList(LIST_ID, "Drinks", kept("Coffee", "Tea")))
        assertEquals(emptyList<ChoiceList>(), repository.storedLists)
    }

    private companion object {
        const val LIST_ID = "drinks"
    }
}
