package commanderpepper.helpmechoose.ui.lists

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import commanderpepper.helpmechoose.domain.model.RankedItem
import commanderpepper.helpmechoose.domain.model.Trophy
import commanderpepper.helpmechoose.resources.Res
import commanderpepper.helpmechoose.resources.cancel
import commanderpepper.helpmechoose.resources.collapse_list
import commanderpepper.helpmechoose.resources.delete
import commanderpepper.helpmechoose.resources.edit
import commanderpepper.helpmechoose.resources.delete_list_message
import commanderpepper.helpmechoose.resources.delete_list_title
import commanderpepper.helpmechoose.resources.expand_list
import commanderpepper.helpmechoose.resources.ic_delete
import commanderpepper.helpmechoose.resources.ic_edit
import commanderpepper.helpmechoose.resources.ic_expand_more
import commanderpepper.helpmechoose.resources.ic_sort
import commanderpepper.helpmechoose.resources.no_items_yet
import commanderpepper.helpmechoose.resources.sort
import commanderpepper.helpmechoose.ui.BottomInsets
import commanderpepper.helpmechoose.ui.RankedItemRow
import commanderpepper.helpmechoose.ui.home.HMCItem
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun HMCListUI(
    modifier: Modifier = Modifier,
    state: LazyListState = rememberLazyListState(),
    hmcList: List<HMCItem>,
    selectedListId: String? = null,
    onHMCClick: (String) -> Unit,
    onSortClick: (String) -> Unit,
    onEditClick: (String) -> Unit,
    onDeleteClick: (String) -> Unit
) {
    LazyColumn(
        modifier = modifier,
        state = state,
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.Top),
        // Room below the last card so the New List button doesn't cover its buttons. The bottom inset is
        // inside the list, so cards scroll behind the gesture bar and the last one still ends above it
        contentPadding = BottomInsets.add(WindowInsets(left = 16.dp, top = 16.dp, right = 16.dp, bottom = 88.dp)).asPaddingValues()
    ) {
        // Keyed by id so each card keeps its expanded state when lists are added or deleted
        items(items = hmcList, key = { it.id }, contentType = { "card" }) { item ->
            HMCListRowUI(
                hmcItem = item,
                selected = item.id == selectedListId,
                onHMCClick = onHMCClick,
                onSortClick = onSortClick,
                onEditClick = onEditClick,
                onDeleteClick = onDeleteClick
            )
        }
    }
}

/**
 * A list's card. Tapping it opens the list; the expand button shows its top three items and the
 * Delete, Edit and Sort buttons.
 * [selected] marks the list open beside Home on a wide window.
 */
@Composable
fun HMCListRowUI(
    modifier: Modifier = Modifier,
    hmcItem: HMCItem,
    selected: Boolean = false,
    onSortClick: (String) -> Unit,
    onHMCClick: (String) -> Unit,
    onEditClick: (String) -> Unit,
    onDeleteClick: (String) -> Unit,
    initiallyExpanded: Boolean = false
) {
    var expanded by rememberSaveable { mutableStateOf(initiallyExpanded) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    if (showDeleteDialog) {
        DeleteListDialog(
            listName = hmcItem.name,
            onConfirm = {
                showDeleteDialog = false
                onDeleteClick(hmcItem.id)
            },
            onDismiss = { showDeleteDialog = false }
        )
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        onClick = { onHMCClick(hmcItem.id) },
        colors = if (selected) {
            CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
        } else {
            CardDefaults.cardColors()
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                modifier = Modifier.weight(1f),
                text = hmcItem.name,
                style = MaterialTheme.typography.titleMedium
            )
            val arrowRotation by animateFloatAsState(targetValue = if (expanded) 180f else 0f)
            IconButton(onClick = { expanded = !expanded }) {
                Icon(
                    // Read while drawing, so the animation doesn't recompose the card on every frame
                    modifier = Modifier.graphicsLayer { rotationZ = arrowRotation },
                    painter = painterResource(Res.drawable.ic_expand_more),
                    contentDescription = stringResource(
                        if (expanded) Res.string.collapse_list else Res.string.expand_list,
                        hmcItem.name
                    )
                )
            }
        }

        AnimatedVisibility(visible = expanded) {
            Column {
                TopItems(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    items = hmcItem.topItems
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                ) {
                    TextButton(
                        onClick = { showDeleteDialog = true },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) {
                        ButtonIcon(painterResource(Res.drawable.ic_delete))
                        Text(text = stringResource(Res.string.delete))
                    }
                    TextButton(onClick = { onEditClick(hmcItem.id) }) {
                        ButtonIcon(painterResource(Res.drawable.ic_edit))
                        Text(text = stringResource(Res.string.edit))
                    }
                    Button(onClick = { onSortClick(hmcItem.id) }) {
                        ButtonIcon(painterResource(Res.drawable.ic_sort))
                        Text(text = stringResource(Res.string.sort))
                    }
                }
            }
        }
    }
}

@Composable
private fun TopItems(modifier: Modifier = Modifier, items: List<RankedItem>) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (items.isEmpty()) {
            Text(text = stringResource(Res.string.no_items_yet), style = MaterialTheme.typography.bodyMedium)
        }
        items.forEach { item -> RankedItemRow(item = item) }
    }
}

@Composable
private fun ButtonIcon(painter: Painter) {
    Icon(
        modifier = Modifier.size(ButtonDefaults.IconSize),
        painter = painter,
        contentDescription = null
    )
    Spacer(modifier = Modifier.width(ButtonDefaults.IconSpacing))
}

@Composable
private fun DeleteListDialog(listName: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(Res.string.delete_list_title)) },
        text = { Text(text = stringResource(Res.string.delete_list_message, listName)) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(text = stringResource(Res.string.delete))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(Res.string.cancel))
            }
        }
    )
}

@Composable
@Preview
fun HMCListRowUIPreview() {
    HMCListRowUI(
        hmcItem = HMCItem(
            id = "1",
            name = "Drinks",
            topItems = listOf(
                RankedItem(name = "Juice", points = 2, trophy = Trophy.GOLD),
                RankedItem(name = "Coffee", points = 0, trophy = Trophy.SILVER),
                RankedItem(name = "Tea", points = -2, trophy = Trophy.BRONZE)
            )
        ),
        onHMCClick = { },
        onSortClick = { },
        onEditClick = { },
        onDeleteClick = { },
        initiallyExpanded = true
    )
}
