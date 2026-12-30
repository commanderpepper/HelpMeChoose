package commanderpepper.helpmechoose.ui.newlist

import androidx.lifecycle.viewModelScope
import commanderpepper.helpmechoose.domain.usecase.CreateListResult
import commanderpepper.helpmechoose.domain.usecase.CreateListUseCase
import commanderpepper.helpmechoose.domain.validation.NewListInput
import commanderpepper.helpmechoose.domain.validation.findListProblem
import commanderpepper.helpmechoose.domain.validation.itemKey
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class HMCNewListViewModel(private val createList: CreateListUseCase) : ListFormViewModel() {

    override fun save() {
        val state = mutableState.value
        if (!state.canSave) return
        mutableState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val result = createList(name = state.name, items = state.allItemTexts)
            mutableState.update {
                when (result) {
                    is CreateListResult.Created -> it.copy(isSaving = false, savedListId = result.listId)
                    // canSave already ran the same checks, so this shouldn't happen
                    is CreateListResult.Invalid -> it.copy(isSaving = false)
                }
            }
        }
    }
}

/**
 * One item row. The id keeps each row's text field (and its focus) in place as rows come and go.
 * [original] is the item's saved name when editing a list, and null for an item added in the form.
 */
data class NewListItem(val id: Int, val text: String, val original: String? = null)

data class NewListUIState(
    val name: String = "",
    val items: List<NewListItem> = emptyList(),
    val draft: String = "",
    val isSaving: Boolean = false,
    /** The list's id once it's saved, for opening it. */
    val savedListId: String? = null,
    /** Editing a list: true until its name and items are read. */
    val isLoading: Boolean = false,
    /** Editing a list: its name and items as saved. Save stays off until the form differs from them. */
    val saved: NewListInput? = null
) {
    internal val allItemTexts: List<String> get() = items.map { it.text } + draft

    internal val input: NewListInput get() = NewListInput.of(name, allItemTexts)

    /** Save is available once the list has a name, at least two items and no repeats, and when editing, a change. */
    val canSave: Boolean
        get() = !isLoading && !isSaving && savedListId == null && input != saved && findListProblem(input) == null

    /** Shows the "add at least two" hint. Counts the "Add item" row if something is typed in it. */
    val needsMoreItems: Boolean get() = input.items.size < 2

    /** Rows that repeat an earlier row; the first one of each is left alone. */
    val duplicateItemIds: Set<Int>
        get() {
            val seen = mutableSetOf<String>()
            return items.filter { it.text.isNotBlank() && !seen.add(itemKey(it.text)) }.map { it.id }.toSet()
        }

    /** What's typed in the "Add item" row is already one of the items. */
    val draftIsDuplicate: Boolean
        get() = draft.isNotBlank() && items.any { itemKey(it.text) == itemKey(draft) }
}
