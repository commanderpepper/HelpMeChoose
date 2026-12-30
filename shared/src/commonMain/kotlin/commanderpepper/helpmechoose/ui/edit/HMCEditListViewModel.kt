package commanderpepper.helpmechoose.ui.edit

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import commanderpepper.helpmechoose.domain.usecase.EditedItem
import commanderpepper.helpmechoose.domain.usecase.ObserveRankedListUseCase
import commanderpepper.helpmechoose.domain.usecase.UpdateListResult
import commanderpepper.helpmechoose.domain.usecase.UpdateListUseCase
import commanderpepper.helpmechoose.ui.navigation.EditListRoute
import commanderpepper.helpmechoose.ui.newlist.ListFormViewModel
import commanderpepper.helpmechoose.ui.newlist.NewListUIState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Edit List: the New List form, filled in with a saved list. Items are listed in the order Detail
 * ranks them, and each remembers its saved name, so renaming one keeps its answers.
 */
class HMCEditListViewModel(
    savedStateHandle: SavedStateHandle,
    observeRankedList: ObserveRankedListUseCase,
    private val updateList: UpdateListUseCase
) : ListFormViewModel(NewListUIState(isLoading = true)) {

    private val listId: String = savedStateHandle.toRoute<EditListRoute>().listId

    private val _isMissing = MutableStateFlow(false)
    /** The list doesn't exist (any more), so there's nothing to edit. */
    val isMissing: StateFlow<Boolean> = _isMissing.asStateFlow()

    init {
        // Read once: the form is the user's to change from here on
        viewModelScope.launch {
            val ranked = observeRankedList(listId).first()
            if (ranked == null) _isMissing.value = true
            else load(name = ranked.list.name, items = ranked.items.map { it.name })
        }
    }

    override fun save() {
        val state = mutableState.value
        if (!state.canSave) return
        mutableState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val items = state.items.map { EditedItem(original = it.original, text = it.text) } +
                EditedItem(original = null, text = state.draft)
            when (updateList(listId = listId, name = state.name, items = items)) {
                UpdateListResult.Updated -> mutableState.update { it.copy(isSaving = false, savedListId = listId) }
                UpdateListResult.Missing -> _isMissing.value = true
                // canSave already ran the same checks, so this shouldn't happen
                is UpdateListResult.Invalid -> mutableState.update { it.copy(isSaving = false) }
            }
        }
    }
}
