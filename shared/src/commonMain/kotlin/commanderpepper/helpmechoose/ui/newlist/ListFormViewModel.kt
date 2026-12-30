package commanderpepper.helpmechoose.ui.newlist

import androidx.lifecycle.ViewModel
import commanderpepper.helpmechoose.domain.validation.itemKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * The list form shared by New List and Edit List: a name, the items, and the "Add item" row.
 * Each screen decides what [save] does.
 */
abstract class ListFormViewModel(initialState: NewListUIState = NewListUIState()) : ViewModel() {

    protected val mutableState = MutableStateFlow(initialState)
    val state: StateFlow<NewListUIState> = mutableState.asStateFlow()

    private var nextItemId = 0

    /**
     * Fills the form with a saved list's name and items. The form is compared with them to tell if
     * there's anything to save.
     */
    protected fun load(name: String, items: List<String>) {
        val rows = items.map { item -> NewListItem(id = nextItemId++, text = item, original = item) }
        mutableState.update { it.copy(name = name, items = rows, draft = "", isLoading = false) }
        mutableState.update { it.copy(saved = it.input) }
    }

    fun setName(name: String) {
        mutableState.update { it.copy(name = name) }
    }

    /** The text in the "Add item" row at the bottom. */
    fun setDraft(text: String) {
        mutableState.update { it.copy(draft = text) }
    }

    /** Turns the "Add item" row into an item, unless it's blank or already in the list. */
    fun addDraft() {
        mutableState.update { state ->
            if (state.draft.isBlank() || state.draftIsDuplicate) state
            else state.copy(items = state.items + NewListItem(nextItemId++, state.draft.trim()), draft = "")
        }
    }

    fun updateItem(id: Int, text: String) {
        mutableState.update { state ->
            state.copy(items = state.items.map { if (it.id == id) it.copy(text = text) else it })
        }
    }

    fun removeItem(id: Int) {
        mutableState.update { state -> state.copy(items = state.items.filterNot { it.id == id }) }
    }

    /**
     * Adds imported items after the ones already in the form, skipping any it already has (ignoring
     * case), and sets the list's name if [name] is given. The "Add item" row is left as it is.
     */
    fun addItems(texts: List<String>, name: String? = null) {
        mutableState.update { state ->
            val known = state.items.map { itemKey(it.text) }.toMutableSet()
            val added = texts
                .map { it.trim() }
                .filter { it.isNotEmpty() && known.add(itemKey(it)) }
                .map { NewListItem(nextItemId++, it) }
            state.copy(items = state.items + added, name = name ?: state.name)
        }
    }

    /** Saves the list, including whatever is typed in the "Add item" row. Does nothing unless [NewListUIState.canSave]. */
    abstract fun save()
}
