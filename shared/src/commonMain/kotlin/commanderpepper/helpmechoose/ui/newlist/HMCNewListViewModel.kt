package commanderpepper.helpmechoose.ui.newlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import commanderpepper.helpmechoose.domain.model.ListProblem
import commanderpepper.helpmechoose.domain.usecase.CreateListResult
import commanderpepper.helpmechoose.domain.usecase.CreateListUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class HMCNewListViewModel(private val createList: CreateListUseCase): ViewModel() {

    private val _newListUIState: MutableStateFlow<NewListUIState> = MutableStateFlow(NewListUIState())
    val newListUIState: StateFlow<NewListUIState> = _newListUIState

    private val _saveToDbState: MutableStateFlow<SaveToDBStates> = MutableStateFlow(SaveToDBStates.NoAction)
    val saveToDBStates: StateFlow<SaveToDBStates> = _saveToDbState

    fun addName(newName: String){
        if(newName.isNotEmpty()){
            viewModelScope.launch {
                _newListUIState.emit(_newListUIState.value.copy(name = newName))
            }
        }
    }

    fun addItem(item: String){
        if(item.isNotEmpty()){
            viewModelScope.launch {
                val updatedList = _newListUIState.value.values + item
                _newListUIState.emit(_newListUIState.value.copy(values = updatedList))
            }
        }
    }

    fun saveToDB() {
        viewModelScope.launch {
            val state = _newListUIState.value
            val saveState = when (val result = createList(name = state.name, items = state.values)) {
                is CreateListResult.Created -> SaveToDBStates.Success
                is CreateListResult.Invalid -> SaveToDBStates.Error(message = result.problem.message())
            }
            _saveToDbState.emit(saveState)
        }
    }

    fun dismissClicked(){
        viewModelScope.launch {
            _saveToDbState.emit(SaveToDBStates.NoAction)
        }
    }

    fun removeItem(item: String) {
        viewModelScope.launch {
            val list = _newListUIState.value.values.toMutableList()
            list.remove(item)
            _newListUIState.value = _newListUIState.value.copy(values = list)
        }
    }

    private fun ListProblem.message(): String = when (this) {
        ListProblem.NO_NAME_AND_NO_ITEMS -> "You've got no name for your list and no items either"
        ListProblem.NO_NAME -> "You've got no name for your list"
        ListProblem.NO_ITEMS -> "You've got no items in your list"
        ListProblem.ONLY_ONE_ITEM -> "That's hardly a list"
    }
}

data class NewListUIState(
    val name: String = "",
    val values: List<String> = emptyList()
)

sealed class SaveToDBStates {
    object NoAction: SaveToDBStates()
    object Success: SaveToDBStates()
    data class Error(val message: String): SaveToDBStates()
}
