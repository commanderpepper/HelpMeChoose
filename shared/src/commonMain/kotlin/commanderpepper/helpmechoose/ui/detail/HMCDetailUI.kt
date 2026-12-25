package commanderpepper.helpmechoose.ui.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import commanderpepper.helpmechoose.domain.model.Placing
import commanderpepper.helpmechoose.domain.model.Trophy
import commanderpepper.helpmechoose.resources.Res
import commanderpepper.helpmechoose.resources.place_first
import commanderpepper.helpmechoose.resources.place_second
import commanderpepper.helpmechoose.resources.place_third
import commanderpepper.helpmechoose.resources.points
import commanderpepper.helpmechoose.resources.sort_list
import commanderpepper.helpmechoose.ui.TrophyIcon
import commanderpepper.helpmechoose.ui.sort.SortChoiceSheet
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** Test tags for the podium steps, by place. */
object PodiumTags {
    fun step(place: Int) = "podium-step-$place"
}

@Composable
fun HMCDetailUI(
    modifier: Modifier = Modifier,
    viewModel: HMCDetailViewModel = koinViewModel(),
    onSortClick: (listId: String, resume: Boolean) -> Unit
) {
    val hmcDetailUIState = viewModel.hmcDetailUIState.collectAsStateWithLifecycle()
    HMCDetailUI(
        modifier = modifier,
        hmcDetailUIState = hmcDetailUIState.value,
        onSortClick = onSortClick
    )
}

@Composable
fun HMCDetailUI(
    modifier: Modifier = Modifier,
    hmcDetailUIState: HMCDetailUIState,
    onSortClick: (listId: String, resume: Boolean) -> Unit
) {
    Box(modifier = modifier.fillMaxSize()) {
        when (hmcDetailUIState) {
            HMCDetailUIState.Error -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(text = "Something went wrong")
                }
            }

            HMCDetailUIState.Loading -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            is HMCDetailUIState.Success -> {
                val list = hmcDetailUIState.hmcDetailList
                // The continue-or-start-over sheet, for a sort left part way through
                var showSortChoice by remember { mutableStateOf(false) }
                if (showSortChoice) {
                    SortChoiceSheet(
                        listName = list.name,
                        progress = list.progress,
                        onContinue = { onSortClick(list.id, true) },
                        onStartOver = { onSortClick(list.id, false) },
                        onDismiss = { showSortChoice = false }
                    )
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    // Room below the last row so the Sort button doesn't cover it
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        Text(text = list.name, style = MaterialTheme.typography.headlineMedium)
                    }
                    item {
                        Podium(
                            modifier = Modifier.padding(top = 16.dp),
                            first = list.first,
                            second = list.second,
                            third = list.third
                        )
                    }
                    if (list.rest.isNotEmpty()) {
                        item { HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp)) }
                    }
                    list.rest.forEach { placing ->
                        items(items = placing.names, key = { it }) { name ->
                            PlaceRow(place = placing.place, name = name, points = placing.points)
                        }
                    }
                }
                Button(
                    modifier = Modifier
                        .padding(16.dp)
                        .align(Alignment.BottomEnd),
                    onClick = {
                        if (list.progress.isPartlySorted) showSortChoice = true else onSortClick(list.id, false)
                    }) {
                    Text(text = stringResource(Res.string.sort_list, list.name))
                }
            }
        }
    }
}

/** The podium, Olympic style: 2nd on the left, 1st raised in the middle, 3rd on the right. */
@Composable
private fun Podium(modifier: Modifier = Modifier, first: Placing?, second: Placing?, third: Placing?) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        PodiumStep(Modifier.weight(1f), place = 2, placing = second, Trophy.SILVER, Res.string.place_second, 88.dp)
        PodiumStep(Modifier.weight(1f), place = 1, placing = first, Trophy.GOLD, Res.string.place_first, 120.dp)
        PodiumStep(Modifier.weight(1f), place = 3, placing = third, Trophy.BRONZE, Res.string.place_third, 64.dp)
    }
}

/**
 * One step: its trophy, every item sharing the place and their points, standing on a block with the
 * place on it. A place nobody holds (skipped after a tie) shows just the block.
 */
@Composable
private fun PodiumStep(
    modifier: Modifier,
    place: Int,
    placing: Placing?,
    trophy: Trophy,
    label: StringResource,
    height: Dp
) {
    Column(
        modifier = modifier
            .testTag(PodiumTags.step(place))
            // Read out as one: "Gold trophy, Juice, 2 pts, 1st"
            .semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (placing != null) {
            TrophyIcon(trophy = trophy, modifier = Modifier.size(32.dp))
            Spacer(modifier = Modifier.height(4.dp))
            placing.names.forEach { name ->
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = pluralStringResource(Res.plurals.points, placing.points, placing.points),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .background(
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(text = stringResource(label), style = MaterialTheme.typography.headlineSmall)
        }
    }
}

/** A place after 3rd. Items sharing a place show the same number. */
@Composable
private fun PlaceRow(place: Int, name: String, points: Int) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            modifier = Modifier.width(40.dp),
            text = place.toString(),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(modifier = Modifier.weight(1f), text = name, style = MaterialTheme.typography.bodyLarge)
        Text(
            text = pluralStringResource(Res.plurals.points, points, points),
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

@Preview
@Composable
fun HMCDetailUITiePreview() {
    HMCDetailUI(
        hmcDetailUIState = HMCDetailUIState.Success(
            HMCDetailListUI(
                id = "1",
                name = "Drinks",
                first = Placing(1, 3, listOf("Juice", "Coffee")),
                second = null,
                third = Placing(3, 1, listOf("Tea")),
                rest = listOf(Placing(4, -2, listOf("Water")), Placing(5, -5, listOf("Milk", "Soda")))
            )
        ),
        onSortClick = { _, _ -> }
    )
}
