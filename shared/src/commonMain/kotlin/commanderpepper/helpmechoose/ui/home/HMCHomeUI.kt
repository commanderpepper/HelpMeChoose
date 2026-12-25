package commanderpepper.helpmechoose.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import commanderpepper.helpmechoose.ui.lists.HMCListUI
import commanderpepper.helpmechoose.ui.sort.SortChoiceSheet
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun HMCHomeUI(
    modifier: Modifier = Modifier,
    hmcHomeViewModel: HMCHomeViewModel = koinViewModel<HMCHomeViewModel>(),
    onHMCClick: (String) -> Unit,
    onSortClick: (listId: String, resume: Boolean) -> Unit,
    onAddClick: () -> Unit,
){
    val homeUIState = hmcHomeViewModel.hmcItemList.collectAsStateWithLifecycle()
    HMCHomeUI(
        modifier = modifier.padding(16.dp),
        homeUIState = homeUIState.value,
        onHMCClick = onHMCClick,
        onSortClick = onSortClick,
        onDeleteClick = hmcHomeViewModel::deleteList,
        onAddClick = onAddClick
    )
}

@Composable
fun HMCHomeUI(
    modifier: Modifier = Modifier,
    homeUIState: HomeUIState,
    onHMCClick: (String) -> Unit,
    onSortClick: (listId: String, resume: Boolean) -> Unit,
    onDeleteClick: (String) -> Unit,
    onAddClick: () -> Unit,
) {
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
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator()
                }
            }
            is HomeUIState.NoData -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(text = "Add a list!")
                }
            }
            is HomeUIState.Success -> {
                HMCListUI(
                    hmcList = homeUIState.hmcItems,
                    onHMCClick = onHMCClick,
                    onDeleteClick = onDeleteClick,
                    onSortClick = { listId ->
                        val item = homeUIState.hmcItems.firstOrNull { it.id == listId } ?: return@HMCListUI
                        // A sort left part way through: ask whether to continue it
                        if (item.progress.isPartlySorted) sortChoiceFor = item else onSortClick(listId, false)
                    }
                )
            }
        }
        Button(
            modifier = Modifier.align(alignment = Alignment.BottomEnd),
            onClick = onAddClick){
            Text(text = "New List")
        }
    }

}

@Preview
@Composable
fun HMCHomeUIPreview(){
    HMCHomeUI(homeUIState = HomeUIState.Success(emptyList()), onHMCClick = {}, onDeleteClick = {}, onAddClick = {}, onSortClick = { _, _ -> })
}