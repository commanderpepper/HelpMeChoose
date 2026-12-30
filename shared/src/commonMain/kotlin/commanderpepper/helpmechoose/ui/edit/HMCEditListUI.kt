package commanderpepper.helpmechoose.ui.edit

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import commanderpepper.helpmechoose.ui.newlist.HMCNewListUI
import org.koin.compose.viewmodel.koinViewModel

/**
 * Editing a list, as a full-screen dialog like New List: the close icon and Save are in the app's
 * top bar (see App). [onSaved] runs once the changes are saved, and [onMissing] if the list is gone.
 */
@Composable
fun HMCEditListUI(
    modifier: Modifier = Modifier,
    viewModel: HMCEditListViewModel = koinViewModel<HMCEditListViewModel>(),
    onSaved: (listId: String) -> Unit,
    onMissing: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val isMissing by viewModel.isMissing.collectAsStateWithLifecycle()

    LaunchedEffect(state.savedListId) {
        state.savedListId?.let(onSaved)
    }
    LaunchedEffect(isMissing) {
        if (isMissing) onMissing()
    }

    if (state.isLoading) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
    } else {
        HMCNewListUI(
            modifier = modifier,
            state = state,
            onNameChange = viewModel::setName,
            onDraftChange = viewModel::setDraft,
            onAddDraft = viewModel::addDraft,
            onItemChange = viewModel::updateItem,
            onItemRemove = viewModel::removeItem,
            onImport = viewModel::addItems,
            // Unlike New List, don't open the keyboard straight away: an edit is often to one item
            focusNameOnStart = false
        )
    }
}
