package commanderpepper.helpmechoose.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import commanderpepper.helpmechoose.resources.Res
import commanderpepper.helpmechoose.resources.ic_add
import commanderpepper.helpmechoose.resources.new_list_button
import commanderpepper.helpmechoose.ui.BottomInsets
import commanderpepper.helpmechoose.ui.lists.HMCListUI
import commanderpepper.helpmechoose.ui.sort.SortChoiceSheet
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun HMCHomeUI(
    modifier: Modifier = Modifier,
    hmcHomeViewModel: HMCHomeViewModel = koinViewModel<HMCHomeViewModel>(),
    selectedListId: String? = null,
    onHMCClick: (String) -> Unit,
    onSortClick: (listId: String, resume: Boolean) -> Unit,
    onEditClick: (String) -> Unit,
    onAddClick: () -> Unit,
){
    val homeUIState = hmcHomeViewModel.hmcItemList.collectAsStateWithLifecycle()
    HMCHomeUI(
        modifier = modifier,
        homeUIState = homeUIState.value,
        selectedListId = selectedListId,
        onHMCClick = onHMCClick,
        onSortClick = onSortClick,
        onEditClick = onEditClick,
        onDeleteClick = hmcHomeViewModel::deleteList,
        onAddClick = onAddClick
    )
}

@Composable
fun HMCHomeUI(
    modifier: Modifier = Modifier,
    homeUIState: HomeUIState,
    selectedListId: String? = null,
    onHMCClick: (String) -> Unit,
    onSortClick: (listId: String, resume: Boolean) -> Unit,
    onEditClick: (String) -> Unit,
    onDeleteClick: (String) -> Unit,
    onAddClick: () -> Unit,
) {
    val listState = rememberLazyListState()
    // The list whose Sort was tapped, while the continue-or-start-over sheet is open
    var sortChoiceFor by remember { mutableStateOf<HMCItem?>(null) }
    sortChoiceFor?.let { item ->
        SortChoiceSheet(
            listName = item.name,
            progress = item.progress,
            onContinue = { onSortClick(item.id, true) },
            onStartOver = { onSortClick(item.id, false) },
            onDismiss = { sortChoiceFor = null }
        )
    }

    Box(modifier = modifier.fillMaxSize()){
        when(homeUIState){
            HomeUIState.Loading -> {
                Column(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator()
                }
            }
            is HomeUIState.NoData -> {
                Column(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(text = "Add a list!")
                }
            }
            is HomeUIState.Success -> {
                HMCListUI(
                    state = listState,
                    selectedListId = selectedListId,
                    hmcList = homeUIState.hmcItems,
                    onHMCClick = onHMCClick,
                    onDeleteClick = onDeleteClick,
                    onEditClick = onEditClick,
                    onSortClick = { listId ->
                        val item = homeUIState.hmcItems.firstOrNull { it.id == listId } ?: return@HMCListUI
                        // A sort left part way through: ask whether to continue it
                        if (item.progress.isPartlySorted) sortChoiceFor = item else onSortClick(listId, false)
                    }
                )
            }
        }
        NewListButton(
            modifier = Modifier
                .align(alignment = Alignment.BottomEnd)
                .windowInsetsPadding(BottomInsets)
                .padding(16.dp),
            listState = listState,
            showsLists = homeUIState is HomeUIState.Success,
            onClick = onAddClick
        )
    }

}

/**
 * New List, shrinking to just the + while scrolling down the lists, so it covers less of them.
 * The scroll direction is read here, so a change of direction recomposes only this button.
 */
@Composable
private fun NewListButton(modifier: Modifier, listState: LazyListState, showsLists: Boolean, onClick: () -> Unit) {
    val expanded = !showsLists || listState.isScrollingUp()
    val newList = stringResource(Res.string.new_list_button)
    ExtendedFloatingActionButton(
        modifier = modifier,
        onClick = onClick,
        expanded = expanded,
        icon = {
            // The FAB hides its label from screen readers and is named by its icon instead
            Icon(painter = painterResource(Res.drawable.ic_add), contentDescription = newList)
        },
        text = { Text(text = newList) }
    )
}

/**
 * Whether the list was last scrolled up (or not scrolled at all), comparing each scroll position
 * with the one before.
 */
@Composable
private fun LazyListState.isScrollingUp(): Boolean = remember(this) {
    // Plain variables, not state: the calculation updates them after reading the scroll position,
    // and writing state it had just read would be a backwards write
    var previousIndex = firstVisibleItemIndex
    var previousOffset = firstVisibleItemScrollOffset
    derivedStateOf {
        val up = if (previousIndex != firstVisibleItemIndex) {
            previousIndex > firstVisibleItemIndex
        } else {
            previousOffset >= firstVisibleItemScrollOffset
        }
        previousIndex = firstVisibleItemIndex
        previousOffset = firstVisibleItemScrollOffset
        up
    }
}.value

@Preview
@Composable
fun HMCHomeUIPreview(){
    HMCHomeUI(homeUIState = HomeUIState.Success(emptyList()), onHMCClick = {}, onDeleteClick = {}, onAddClick = {}, onSortClick = { _, _ -> }, onEditClick = {})
}