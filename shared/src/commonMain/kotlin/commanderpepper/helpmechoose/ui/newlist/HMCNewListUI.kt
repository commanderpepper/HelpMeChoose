package commanderpepper.helpmechoose.ui.newlist

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import commanderpepper.helpmechoose.resources.Res
import commanderpepper.helpmechoose.resources.add_at_least_two
import commanderpepper.helpmechoose.resources.add_item
import commanderpepper.helpmechoose.resources.already_in_list
import commanderpepper.helpmechoose.resources.ic_add
import commanderpepper.helpmechoose.resources.ic_close
import commanderpepper.helpmechoose.resources.import_button
import commanderpepper.helpmechoose.resources.items
import commanderpepper.helpmechoose.resources.list_name
import commanderpepper.helpmechoose.resources.remove_item
import commanderpepper.helpmechoose.ui.BottomInsets
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** Test tags for the name field and the "Add item" row. */
object NewListTags {
    const val NAME = "new-list-name"
    const val ADD_ITEM = "new-list-add-item"
}

/**
 * Making a new list, as a full-screen dialog: the close icon and Save are in the app's top bar
 * (see App). Items are added inline: type in the "Add item" row and press Enter for the next one.
 */
@Composable
fun HMCNewListUI(
    modifier: Modifier = Modifier,
    viewModel: HMCNewListViewModel = koinViewModel<HMCNewListViewModel>(),
    onListCreated: (listId: String) -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    // Navigates once per saved list; the callback returns straight away, so it needs no coroutine
    state.savedListId?.let { id -> SideEffect(id) { onListCreated(id) } }

    HMCNewListUI(
        modifier = modifier,
        state = state,
        onNameChange = viewModel::setName,
        onDraftChange = viewModel::setDraft,
        onAddDraft = viewModel::addDraft,
        onItemChange = viewModel::updateItem,
        onItemRemove = viewModel::removeItem,
        onImport = viewModel::addItems
    )
}

@Composable
fun HMCNewListUI(
    modifier: Modifier = Modifier,
    state: NewListUIState,
    onNameChange: (String) -> Unit,
    onDraftChange: (String) -> Unit,
    onAddDraft: () -> Unit,
    onItemChange: (id: Int, text: String) -> Unit,
    onItemRemove: (id: Int) -> Unit,
    onImport: (items: List<String>, name: String?) -> Unit,
    focusNameOnStart: Boolean = true
) {
    val nameFocus = remember { FocusRequester() }
    if (focusNameOnStart) {
        // requestFocus() returns straight away, so it needs no coroutine
        SideEffect(Unit) { nameFocus.requestFocus() }
    }
    val duplicateIds = state.duplicateItemIds
    var showImport by rememberSaveable { mutableStateOf(false) }
    if (showImport) {
        ImportItemsDialog(
            existingItems = state.items.map { it.text },
            onDismiss = { showImport = false },
            onImport = { items, name ->
                showImport = false
                onImport(items, name)
            }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            // Above the keyboard while it's open; behind the gesture bar, and ending above it, while it's not
            .imePadding()
            .verticalScroll(rememberScrollState())
            .windowInsetsPadding(BottomInsets)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedTextField(
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(nameFocus)
                .testTag(NewListTags.NAME),
            value = state.name,
            onValueChange = onNameChange,
            label = { Text(stringResource(Res.string.list_name)) },
            singleLine = true,
            // Enter moves on to the items
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Next
            )
        )

        Spacer(modifier = Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                modifier = Modifier.weight(1f),
                text = stringResource(Res.string.items),
                style = MaterialTheme.typography.titleSmall
            )
            // Several items at once, pasted or typed with commas or one per line
            TextButton(onClick = { showImport = true }) {
                Text(text = stringResource(Res.string.import_button))
            }
        }

        state.items.forEach { item ->
            key(item.id) {
                ItemRow(
                    text = item.text,
                    isDuplicate = item.id in duplicateIds,
                    onTextChange = { onItemChange(item.id, it) },
                    onRemove = { onItemRemove(item.id) }
                )
            }
        }

        AddItemRow(
            text = state.draft,
            isDuplicate = state.draftIsDuplicate,
            onTextChange = onDraftChange,
            onAdd = onAddDraft
        )

        if (state.needsMoreItems) {
            Text(
                text = stringResource(Res.string.add_at_least_two),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** An item already added: editable in place, with a button to remove it. Enter moves to the next row. */
@Composable
private fun ItemRow(
    text: String,
    isDuplicate: Boolean,
    onTextChange: (String) -> Unit,
    onRemove: () -> Unit
) {
    OutlinedTextField(
        modifier = Modifier.fillMaxWidth(),
        value = text,
        onValueChange = onTextChange,
        singleLine = true,
        isError = isDuplicate,
        supportingText = if (isDuplicate) {
            { Text(stringResource(Res.string.already_in_list)) }
        } else null,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Sentences,
            imeAction = ImeAction.Next
        ),
        trailingIcon = {
            IconButton(onClick = onRemove) {
                Icon(
                    painter = painterResource(Res.drawable.ic_close),
                    contentDescription = stringResource(Res.string.remove_item, text)
                )
            }
        }
    )
}

/**
 * The empty row at the bottom. Enter (or the add button) turns it into an item and keeps the cursor
 * here for the next one, so several items can be typed in a row.
 */
@Composable
private fun AddItemRow(
    text: String,
    isDuplicate: Boolean,
    onTextChange: (String) -> Unit,
    onAdd: () -> Unit
) {
    OutlinedTextField(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(NewListTags.ADD_ITEM),
        value = text,
        onValueChange = onTextChange,
        placeholder = { Text(stringResource(Res.string.add_item)) },
        singleLine = true,
        isError = isDuplicate,
        supportingText = if (isDuplicate) {
            { Text(stringResource(Res.string.already_in_list)) }
        } else null,
        // A hint while the row is empty; once typing starts, the add button on the right takes over
        leadingIcon = if (text.isEmpty()) {
            { Icon(painter = painterResource(Res.drawable.ic_add), contentDescription = null) }
        } else null,
        trailingIcon = if (text.isNotBlank() && !isDuplicate) {
            {
                IconButton(onClick = onAdd) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_add),
                        contentDescription = stringResource(Res.string.add_item)
                    )
                }
            }
        } else null,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Sentences,
            imeAction = ImeAction.Next
        ),
        keyboardActions = KeyboardActions(onNext = { onAdd() })
    )
}

@Preview
@Composable
fun HMCNewListUIEmptyPreview() {
    HMCNewListUI(
        state = NewListUIState(),
        onNameChange = {},
        onDraftChange = {},
        onAddDraft = {},
        onItemChange = { _, _ -> },
        onItemRemove = {},
        onImport = { _, _ -> },
        focusNameOnStart = false
    )
}

@Preview
@Composable
fun HMCNewListUIWithItemsPreview() {
    HMCNewListUI(
        state = NewListUIState(
            name = "Drinks",
            items = listOf(NewListItem(0, "Tea"), NewListItem(1, "Coffee"), NewListItem(2, "tea")),
            draft = "Ju"
        ),
        onNameChange = {},
        onDraftChange = {},
        onAddDraft = {},
        onItemChange = { _, _ -> },
        onItemRemove = {},
        onImport = { _, _ -> },
        focusNameOnStart = false
    )
}
