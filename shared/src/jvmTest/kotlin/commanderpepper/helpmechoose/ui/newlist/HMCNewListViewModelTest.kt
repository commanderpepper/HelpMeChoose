package commanderpepper.helpmechoose.ui.newlist

import commanderpepper.helpmechoose.domain.FakeChoiceListRepository
import commanderpepper.helpmechoose.domain.model.ChoiceList
import commanderpepper.helpmechoose.domain.model.Comparison
import commanderpepper.helpmechoose.domain.usecase.CreateListUseCase
import commanderpepper.helpmechoose.ui.MainDispatcherRule
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class HMCNewListViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeChoiceListRepository()
    private val viewModel = HMCNewListViewModel(CreateListUseCase(repository, newId = { "new-id" }))
    private val state get() = viewModel.state.value

    private fun type(item: String) {
        viewModel.setDraft(item)
        viewModel.addDraft()
    }

    @Test
    fun `adding the draft turns it into an item and clears the row`() {
        type("Tea")
        type("  Coffee ")

        assertEquals(listOf("Tea", "Coffee"), state.items.map { it.text })
        assertEquals("", state.draft)
    }

    @Test
    fun `a blank draft isn't added`() {
        type("   ")

        assertTrue(state.items.isEmpty())
    }

    @Test
    fun `a draft that repeats an item is flagged and not added`() {
        type("Tea")
        viewModel.setDraft("TEA")

        assertTrue(state.draftIsDuplicate)
        viewModel.addDraft()
        assertEquals(listOf("Tea"), state.items.map { it.text })
        assertEquals("TEA", state.draft)
    }

    @Test
    fun `items can be edited and removed by id`() {
        type("Tea")
        type("Cofee")
        val (tea, coffee) = state.items

        viewModel.updateItem(coffee.id, "Coffee")
        viewModel.removeItem(tea.id)

        assertEquals(listOf(NewListItem(coffee.id, "Coffee")), state.items)
    }

    @Test
    fun `editing an item into a repeat flags the later one only`() {
        type("Tea")
        type("Coffee")
        val (tea, coffee) = state.items

        viewModel.updateItem(coffee.id, "tea")

        assertEquals(setOf(coffee.id), state.duplicateItemIds)
        assertFalse(tea.id in state.duplicateItemIds)
        assertFalse(state.canSave)
    }

    @Test
    fun `save becomes available with a name and two items, counting the draft`() {
        assertFalse(state.canSave)
        assertTrue(state.needsMoreItems)

        viewModel.setName("Drinks")
        type("Tea")
        assertFalse(state.canSave)

        // Typed but not added yet still counts
        viewModel.setDraft("Coffee")
        assertTrue(state.canSave)
        assertFalse(state.needsMoreItems)
    }

    @Test
    fun `a blank name keeps save unavailable`() {
        viewModel.setName("   ")
        type("Tea")
        type("Coffee")

        assertFalse(state.canSave)
    }

    @Test
    fun `saving stores the list with the draft included and every pair unanswered`() = runTest {
        viewModel.setName(" Drinks ")
        type("Tea")
        type("Coffee")
        viewModel.setDraft("Juice")

        viewModel.save()
        assertEquals("new-id", viewModel.state.first { it.savedListId != null }.savedListId)

        assertEquals(listOf(ChoiceList("new-id", "Drinks")), repository.storedLists)
        assertEquals(
            listOf(
                Comparison("Coffee", "Juice", null),
                Comparison("Tea", "Coffee", null),
                Comparison("Tea", "Juice", null)
            ),
            repository.storedComparisons("new-id")
        )
        assertFalse(state.canSave)
    }

    @Test
    fun `save does nothing while the list isn't valid`() = runTest {
        viewModel.setName("Drinks")
        type("Tea")

        viewModel.save()

        assertNull(state.savedListId)
        assertTrue(repository.storedLists.isEmpty())
    }

    @Test
    fun `imported items are added after the others, skipping ones already there`() {
        type("Tea")
        viewModel.setDraft("Wat")

        viewModel.addItems(listOf("Juice", " tea ", "Coffee", "  "))

        assertEquals(listOf("Tea", "Juice", "Coffee"), state.items.map { it.text })
        assertTrue(state.items.all { it.original == null })
        // The "Add item" row and the name are left alone
        assertEquals("Wat", state.draft)
        assertEquals("", state.name)
    }

    @Test
    fun `importing can set the name too`() {
        viewModel.setName("Old")

        viewModel.addItems(listOf("Juice", "Coffee"), name = "Drinks")

        assertEquals("Drinks", state.name)
        assertTrue(state.canSave)
    }
}
