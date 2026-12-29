package commanderpepper.helpmechoose

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.v2.runComposeUiTest
import commanderpepper.helpmechoose.domain.model.RankedItem
import commanderpepper.helpmechoose.ui.sort.HMCSortListUI
import commanderpepper.helpmechoose.ui.sort.HMCSortUI
import commanderpepper.helpmechoose.ui.sort.HMCSortUIState
import commanderpepper.helpmechoose.ui.theme.HMCTheme
import org.junit.Test

/** The live ranking on Sort shows which way rows moved after an answer, then the arrows fade. */
@OptIn(ExperimentalTestApi::class)
class SortMovementArrowsTest {

    private fun success(vararg ranking: Pair<String, Int>) = HMCSortUIState.Success(
        hmcSortUI = HMCSortUI(listId = "1", keyOne = "Coffee", keyTwo = "Tea"),
        ranking = ranking.map { (name, points) -> RankedItem(name = name, points = points, trophy = null) },
        pairsLeft = 2,
        totalPairs = 3
    )

    @Test
    fun arrowsShowWhichWayRowsMovedThenFade() = runComposeUiTest {
        var state by mutableStateOf(success("Coffee" to 0, "Juice" to 0, "Tea" to 0))
        mainClock.autoAdvance = false
        setContent {
            HMCTheme(darkTheme = false) {
                HMCSortListUI(hmcSortUIState = state, doneSorting = {}, onButtonClick = { _, _, _ -> })
            }
        }
        mainClock.advanceTimeBy(500)
        onAllNodesWithContentDescription("Moved up").assertCountEquals(0)
        onAllNodesWithContentDescription("Moved down").assertCountEquals(0)

        // Tea beats Coffee: Tea rises to the top, and Coffee and Juice each drop a row
        state = success("Tea" to 1, "Coffee" to 0, "Juice" to 0)
        mainClock.advanceTimeBy(500)
        onAllNodesWithContentDescription("Moved up").assertCountEquals(1)
        onAllNodesWithContentDescription("Moved down").assertCountEquals(2)

        mainClock.advanceTimeBy(2_000)
        onAllNodesWithContentDescription("Moved up").assertCountEquals(0)
        onAllNodesWithContentDescription("Moved down").assertCountEquals(0)
    }
}
