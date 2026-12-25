package commanderpepper.helpmechoose.ui.newlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import commanderpepper.helpmechoose.domain.usecase.CreateListResult
import commanderpepper.helpmechoose.domain.usecase.CreateListUseCase
import commanderpepper.helpmechoose.domain.validation.NewListInput
import commanderpepper.helpmechoose.domain.validation.findListProblem
import commanderpepper.helpmechoose.domain.validation.itemKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class HMCNewListViewModel(private val createList: CreateListUseCase) : ViewModel() {

    private val _state = MutableStateFlow(NewListUIState())
    val state: StateFlow<NewListUIState> = _state.asStateFlow()

    private var nextItemId = 0

    fun setName(name: String) {
        _state.update { it.copy(name = name) }
    }

    /** The text in the "Add item" row at the bottom. */
    fun setDraft(text: String) {
        _state.update { it.copy(draft = text) }
    }

    /** Turns the "Add item" row into an item, unless it's blank or already in the list. */
    fun addDraft() {
        _state.update { state ->
            if (state.draft.isBlank() || state.draftIsDuplicate) state
            else state.copy(items = state.items + NewListItem(nextItemId++, state.draft.trim()), draft = "")
        }
    }

    fun updateItem(id: Int, text: String) {
        _state.update { state ->
            state.copy(items = state.items.map { if (it.id == id) it.copy(text = text) else it })
        }
    }

    fun removeItem(id: Int) {
        _state.update { state -> state.copy(items = state.items.filterNot { it.id == id }) }
    }

    /** Saves the list, including whatever is typed in the "Add item" row. Does nothing unless [NewListUIState.canSave]. */
    fun save() {
        val state = _state.value
        if (!state.canSave) return
        _state.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val result = createList(name = state.name, items = state.allItemTexts)
            _state.update {
                when (result) {
                    is CreateListResult.Created -> it.copy(isSaving = false, savedListId = result.listId)
                    // canSave already ran the same checks, so this shouldn't happen
                    is CreateListResult.Invalid -> it.copy(isSaving = false)
                }
            }
        }
    }
}

/** One item row. The id keeps each row's text field (and its focus) in place as rows come and go. */
data class NewListItem(val id: Int, val text: String)

data class NewListUIState(
    val name: String = "",
    val items: List<NewListItem> = emptyList(),
    val draft: String = "",
    val isSaving: Boolean = false,
    /** The new list's id once it's saved, for opening it. */
    val savedListId: String? = null
) {
    internal val allItemTexts: List<String> get() = items.map { it.text } + draft

    private val input: NewListInput get() = NewListInput.of(name, allItemTexts)

    /** Save is available once the list has a name, at least two items and no repeats. */
    val canSave: Boolean get() = !isSaving && savedListId == null && findListProblem(input) == null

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
