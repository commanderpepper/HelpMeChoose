package commanderpepper.helpmechoose.ui.detail

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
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
import commanderpepper.helpmechoose.ui.BottomInsets
import commanderpepper.helpmechoose.ui.TrophyIcon
import commanderpepper.helpmechoose.ui.sort.SortChoiceSheet
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel

/** Test tags for the podium steps, by place. */
object PodiumTags {
    fun step(place: Int) = "podium-step-$place"
}

@Composable
fun HMCDetailUI(
    modifier: Modifier = Modifier,
    viewModel: HMCDetailViewModel = koinViewModel(),
    reveal: Boolean = false,
    onSortClick: (listId: String, resume: Boolean) -> Unit
) {
    val hmcDetailUIState = viewModel.hmcDetailUIState.collectAsStateWithLifecycle()
    HMCDetailUI(
        modifier = modifier,
        hmcDetailUIState = hmcDetailUIState.value,
        reveal = reveal,
        onSortClick = onSortClick
    )
}

@Composable
fun HMCDetailUI(
    modifier: Modifier = Modifier,
    hmcDetailUIState: HMCDetailUIState,
    reveal: Boolean = false,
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
                val podiumReveal = rememberPodiumReveal(play = reveal)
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
                    // Room below the last row so the Sort button doesn't cover it, and for the gesture bar
                    contentPadding = BottomInsets.add(WindowInsets(left = 16.dp, top = 16.dp, right = 16.dp, bottom = 88.dp)).asPaddingValues(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item(contentType = "title") {
                        Text(text = list.name, style = MaterialTheme.typography.headlineMedium)
                    }
                    item(contentType = "podium") {
                        Podium(
                            modifier = Modifier.padding(top = 16.dp),
                            first = list.first,
                            second = list.second,
                            third = list.third,
                            reveal = podiumReveal
                        )
                    }
                    if (list.rest.isNotEmpty()) {
                        item(contentType = "divider") {
                            HorizontalDivider(modifier = Modifier.revealRest(podiumReveal).padding(vertical = 8.dp))
                        }
                    }
                    list.rest.forEach { placing ->
                        items(items = placing.names, key = { it }, contentType = { "row" }) { name ->
                            PlaceRow(
                                modifier = Modifier.revealRest(podiumReveal),
                                place = placing.place,
                                name = name,
                                points = placing.points
                            )
                        }
                    }
                }
                Button(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .windowInsetsPadding(BottomInsets)
                        .padding(16.dp),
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
private fun Podium(
    modifier: Modifier = Modifier,
    first: Placing?,
    second: Placing?,
    third: Placing?,
    reveal: PodiumReveal
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        PodiumStep(Modifier.weight(1f), place = 2, placing = second, Trophy.SILVER, Res.string.place_second, 88.dp, rise = { reveal.second.value })
        PodiumStep(Modifier.weight(1f), place = 1, placing = first, Trophy.GOLD, Res.string.place_first, 120.dp, rise = { reveal.first.value })
        PodiumStep(Modifier.weight(1f), place = 3, placing = third, Trophy.BRONZE, Res.string.place_third, 64.dp, rise = { reveal.third.value })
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
    height: Dp,
    rise: () -> Float
) {
    Column(
        modifier = modifier
            .testTag(PodiumTags.step(place))
            // Read out as one: "Gold trophy, Juice, 2 pts, 1st"
            .semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (placing != null) {
            Column(
                modifier = Modifier.graphicsLayer {
                    // Pop in over the last fifth of the block's rise
                    val landed = ((rise() - 0.8f) / 0.2f).coerceIn(0f, 1f)
                    alpha = landed
                    scaleX = 0.6f + 0.4f * landed
                    scaleY = 0.6f + 0.4f * landed
                },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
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
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .graphicsLayer {
                    // Grow up from the floor
                    scaleY = rise()
                    transformOrigin = TransformOrigin(0.5f, 1f)
                }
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

/**
 * How far each part of the reveal has got, from 0 to 1: the 3rd, 2nd and 1st place blocks, then the
 * rest of the list. Everything starts at 1 (fully shown) unless the reveal is playing.
 */
@Stable
private class PodiumReveal(play: Boolean) {
    private val start = if (play) 0f else 1f
    val third = Animatable(start)
    val second = Animatable(start)
    val first = Animatable(start)
    val rest = Animatable(start)

    /** Medal-ceremony order: 3rd, then 2nd, then 1st, then the rest. */
    val inOrder = listOf(third, second, first, rest)
}

/** Time between one part of the reveal starting and the next. */
private const val RevealStaggerMillis = 350L
private const val RevealPartMillis = 450

/**
 * Plays the podium reveal once, if [play]. It isn't replayed after a configuration change such as
 * rotating, or when coming back to the screen.
 */
@Composable
private fun rememberPodiumReveal(play: Boolean): PodiumReveal {
    var played by rememberSaveable { mutableStateOf(!play) }
    val reveal = remember { PodiumReveal(play = !played) }
    LaunchedEffect(Unit) {
        if (played) return@LaunchedEffect
        played = true
        reveal.inOrder.forEachIndexed { index, part ->
            launch {
                delay(index * RevealStaggerMillis)
                part.animateTo(1f, tween(RevealPartMillis, easing = FastOutSlowInEasing))
            }
        }
    }
    return reveal
}

/** Fades and slides the rest of the list in once the podium is up. */
private fun Modifier.revealRest(reveal: PodiumReveal) = graphicsLayer {
    val shown = reveal.rest.value
    alpha = shown
    translationY = (1f - shown) * 24.dp.toPx()
}

/** A place after 3rd. Items sharing a place show the same number. */
@Composable
private fun PlaceRow(modifier: Modifier = Modifier, place: Int, name: String, points: Int) {
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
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
