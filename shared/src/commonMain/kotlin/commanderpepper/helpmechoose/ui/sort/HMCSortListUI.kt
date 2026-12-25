package commanderpepper.helpmechoose.ui.sort

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import commanderpepper.helpmechoose.domain.model.Answer
import commanderpepper.helpmechoose.domain.model.RankedItem
import commanderpepper.helpmechoose.domain.model.Trophy
import commanderpepper.helpmechoose.resources.Res
import commanderpepper.helpmechoose.resources.neither
import commanderpepper.helpmechoose.resources.ranking_so_far
import commanderpepper.helpmechoose.resources.which_do_you_like_better
import commanderpepper.helpmechoose.ui.RankedItemRow
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun HMCSortListUI(
    modifier: Modifier = Modifier,
    hmcSortViewModel: HMCSortViewModel = koinViewModel(),
    doneSorting: () -> Unit
) {
    val hmcSortUIState = hmcSortViewModel.hmcSortUIState.collectAsStateWithLifecycle()
    HMCSortListUI(
        modifier = modifier,
        hmcSortUIState = hmcSortUIState.value,
        doneSorting = doneSorting,
        onButtonClick = hmcSortViewModel::answer
    )
}

@Composable
fun HMCSortListUI(
    modifier: Modifier = Modifier,
    hmcSortUIState: HMCSortUIState,
    doneSorting: () -> Unit,
    onButtonClick: (String, String, Answer) -> Unit,
) {
    when (hmcSortUIState) {
        HMCSortUIState.Error -> {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(text = "Something went wrong")
            }
        }

        HMCSortUIState.Loading -> {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                CircularProgressIndicator()
            }
        }

        HMCSortUIState.DoneSorting -> {
            // Navigate once, not on every recomposition
            LaunchedEffect(Unit) { doneSorting() }
        }

        is HMCSortUIState.Success -> {
            val pair = hmcSortUIState.hmcSortUI
            Column(modifier = modifier.fillMaxSize()) {
                Question(
                    keyOne = pair.keyOne,
                    keyTwo = pair.keyTwo,
                    onAnswer = { answer -> onButtonClick(pair.keyOne, pair.keyTwo, answer) }
                )
                HorizontalDivider(modifier = Modifier.padding(top = 16.dp))
                LiveRanking(
                    modifier = Modifier.weight(1f),
                    ranking = hmcSortUIState.ranking
                )
            }
        }
    }
}

/** The pair being asked: "Neither" on top, the two items side by side below it. */
@Composable
private fun Question(keyOne: String, keyTwo: String, onAnswer: (Answer) -> Unit) {
    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(modifier = Modifier.padding(16.dp), text = stringResource(Res.string.which_do_you_like_better))
        Button(onClick = { onAnswer(Answer.NEITHER) }) {
            Text(stringResource(Res.string.neither))
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            Button(onClick = { onAnswer(Answer.FIRST) }) {
                Text(keyOne)
            }
            Button(onClick = { onAnswer(Answer.SECOND) }) {
                Text(keyTwo)
            }
        }
    }
}

/**
 * Every item, ranked by this sort's answers so far. Rows are keyed by item name, so an item slides
 * to its new place when an answer moves it.
 */
@Composable
private fun LiveRanking(modifier: Modifier = Modifier, ranking: List<RankedItem>) {
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Text(
                text = stringResource(Res.string.ranking_so_far),
                style = MaterialTheme.typography.titleSmall
            )
        }
        items(items = ranking, key = { it.name }) { item ->
            RankedItemRow(modifier = Modifier.animateItem(), item = item)
        }
    }
}

@Composable
@Preview
fun HMCSortListUIPreview() {
    HMCSortListUI(
        hmcSortUIState = HMCSortUIState.Success(
            hmcSortUI = HMCSortUI(listId = "1", keyOne = "Coffee", keyTwo = "Tea"),
            ranking = listOf(
                RankedItem("Juice", 2, Trophy.GOLD),
                RankedItem("Coffee", 0, Trophy.SILVER),
                RankedItem("Tea", -2, Trophy.BRONZE)
            )
        ),
        doneSorting = {},
        onButtonClick = { _, _, _ -> }
    )
}
