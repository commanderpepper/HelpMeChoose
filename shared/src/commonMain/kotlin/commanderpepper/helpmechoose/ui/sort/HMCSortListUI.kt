package commanderpepper.helpmechoose.ui.sort

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import commanderpepper.helpmechoose.domain.model.Answer
import commanderpepper.helpmechoose.domain.model.RankedItem
import commanderpepper.helpmechoose.domain.model.Trophy
import commanderpepper.helpmechoose.resources.Res
import commanderpepper.helpmechoose.resources.ic_arrow_downward
import commanderpepper.helpmechoose.resources.ic_arrow_upward
import commanderpepper.helpmechoose.resources.moved_down
import commanderpepper.helpmechoose.resources.moved_up
import commanderpepper.helpmechoose.resources.neither
import commanderpepper.helpmechoose.resources.pairs_left
import commanderpepper.helpmechoose.resources.ranking_so_far
import commanderpepper.helpmechoose.resources.shortcut_key
import commanderpepper.helpmechoose.resources.which_do_you_like_better
import commanderpepper.helpmechoose.ui.BottomInsets
import commanderpepper.helpmechoose.ui.RankedItemRow
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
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
    showShortcuts: Boolean = sortShortcutsEnabled,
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
            SideEffect(Unit) { doneSorting() }
        }

        is HMCSortUIState.Success -> {
            val pair = hmcSortUIState.hmcSortUI
            val onAnswer = { answer: Answer -> onButtonClick(pair.keyOne, pair.keyTwo, answer) }
            Column(
                modifier = modifier
                    .fillMaxSize()
                    .testTag(SortTags.SCREEN)
                    .sortShortcuts(enabled = showShortcuts, onAnswer = onAnswer)
            ) {
                SortProgress(
                    modifier = Modifier.padding(top = 16.dp),
                    pairsLeft = hmcSortUIState.pairsLeft,
                    progress = hmcSortUIState.progress
                )
                Question(
                    keyOne = pair.keyOne,
                    keyTwo = pair.keyTwo,
                    showShortcuts = showShortcuts,
                    onAnswer = onAnswer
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

object SortTags {
    const val SCREEN = "sort-screen"
    const val PROGRESS = "sort-progress"
}

/** How far through the list: a bar that fills as pairs are answered, and how many are left, centered. */
@Composable
private fun SortProgress(modifier: Modifier = Modifier, pairsLeft: Int, progress: Float) {
    val animatedProgress by animateFloatAsState(targetValue = progress)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag(SortTags.PROGRESS),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        LinearProgressIndicator(
            modifier = Modifier.fillMaxWidth(0.6f),
            progress = { animatedProgress }
        )
        Text(
            text = pluralStringResource(Res.plurals.pairs_left, pairsLeft, pairsLeft),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * The pair being asked: "Neither" on top, the two items side by side below it. With shortcuts on,
 * hovering a button shows its key.
 */
@Composable
private fun Question(keyOne: String, keyTwo: String, showShortcuts: Boolean, onAnswer: (Answer) -> Unit) {
    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(modifier = Modifier.padding(16.dp), text = stringResource(Res.string.which_do_you_like_better))
        ShortcutTooltip(key = "3", enabled = showShortcuts) {
            Button(onClick = { onAnswer(Answer.NEITHER) }) {
                Text(stringResource(Res.string.neither))
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            ShortcutTooltip(key = "1", enabled = showShortcuts) {
                Button(onClick = { onAnswer(Answer.FIRST) }) {
                    Text(keyOne)
                }
            }
            ShortcutTooltip(key = "2", enabled = showShortcuts) {
                Button(onClick = { onAnswer(Answer.SECOND) }) {
                    Text(keyTwo)
                }
            }
        }
    }
}

/** Shows "Shortcut: ‹key›" while the pointer is over [content]. Without shortcuts, just [content]. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ShortcutTooltip(key: String, enabled: Boolean, content: @Composable () -> Unit) {
    if (!enabled) {
        content()
        return
    }
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
        tooltip = { PlainTooltip { Text(stringResource(Res.string.shortcut_key, key)) } },
        state = rememberTooltipState()
    ) {
        content()
    }
}

/**
 * Every item, ranked by this sort's answers so far. Rows are keyed by item name, so an item slides
 * to its new place when an answer moves it, and shows an arrow for which way it went. The arrows
 * fade after [MovementShownMillis], or are replaced sooner by the next answer's.
 */
@Composable
private fun LiveRanking(modifier: Modifier = Modifier, ranking: List<RankedItem>) {
    var previous by remember { mutableStateOf(ranking) }
    var movements by remember { mutableStateOf(emptyMap<String, RankMovement>()) }
    LaunchedEffect(ranking) {
        if (ranking == previous) return@LaunchedEffect
        movements = rankMovements(previous, ranking)
        previous = ranking
        delay(MovementShownMillis)
        movements = emptyMap()
    }

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = BottomInsets.add(WindowInsets(left = 16.dp, top = 16.dp, right = 16.dp, bottom = 16.dp)).asPaddingValues(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item(contentType = "header") {
            Text(
                text = stringResource(Res.string.ranking_so_far),
                style = MaterialTheme.typography.titleSmall
            )
        }
        items(items = ranking, key = { it.name }, contentType = { "row" }) { item ->
            RankedItemRow(
                modifier = Modifier.animateItem(),
                item = item,
                badge = { MovementArrow(movement = movements[item.name]) }
            )
        }
    }
}

/** How long the arrows stay after an answer before fading. */
private const val MovementShownMillis = 1_500L

/**
 * An up or down arrow that pops in when [movement] is set and fades when it clears. It always takes
 * the same space, so the points don't shift as arrows come and go.
 */
@Composable
private fun MovementArrow(movement: RankMovement?) {
    // Keep the last direction so the arrow can still be drawn while it fades out.
    var shown by remember { mutableStateOf(movement) }
    if (movement != null) shown = movement
    Box(modifier = Modifier.size(MovementArrowSize), contentAlignment = Alignment.Center) {
        AnimatedVisibility(
            visible = movement != null,
            enter = fadeIn() + scaleIn(initialScale = 0.5f),
            exit = fadeOut()
        ) {
            when (shown) {
                RankMovement.UP -> Icon(
                    painter = painterResource(Res.drawable.ic_arrow_upward),
                    contentDescription = stringResource(Res.string.moved_up),
                    tint = MaterialTheme.colorScheme.secondary
                )
                RankMovement.DOWN -> Icon(
                    painter = painterResource(Res.drawable.ic_arrow_downward),
                    contentDescription = stringResource(Res.string.moved_down),
                    tint = MaterialTheme.colorScheme.error
                )
                null -> Unit
            }
        }
    }
}

private val MovementArrowSize = 18.dp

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
            ),
            pairsLeft = 1,
            totalPairs = 3
        ),
        doneSorting = {},
        onButtonClick = { _, _, _ -> }
    )
}
