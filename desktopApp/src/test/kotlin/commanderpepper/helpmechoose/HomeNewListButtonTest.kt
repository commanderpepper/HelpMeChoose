package commanderpepper.helpmechoose

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.v2.runComposeUiTest
import commanderpepper.helpmechoose.ui.home.HMCHomeUI
import commanderpepper.helpmechoose.ui.home.HMCItem
import commanderpepper.helpmechoose.ui.home.HomeUIState
import commanderpepper.helpmechoose.ui.theme.HMCTheme
import org.junit.Test

/** Home's New List button shrinks to just its + while scrolling down the lists, and grows back on the way up. */
@OptIn(ExperimentalTestApi::class)
class HomeNewListButtonTest {

    private val manyLists = HomeUIState.Success(List(40) { HMCItem(id = "$it", name = "List $it") })

    @Test
    fun shrinksWhileScrollingDownAndGrowsBackScrollingUp() = runComposeUiTest {
        setContent {
            HMCTheme(darkTheme = false) {
                HMCHomeUI(
                    homeUIState = manyLists,
                    onHMCClick = {},
                    onSortClick = { _, _ -> },
                    onEditClick = {},
                    onDeleteClick = {},
                    onAddClick = {}
                )
            }
        }

        // At the top: the full "New List" label. The label is hidden from screen readers (the button
        // is named by its icon either way), so look for it in the unmerged tree
        onNodeWithContentDescription("New List").assertExists()
        onNodeWithText("New List", useUnmergedTree = true).assertExists()

        onNode(hasScrollAction()).performScrollToIndex(30)
        waitForIdle()
        // Shrunk to the +, still named for screen readers
        onNodeWithContentDescription("New List").assertExists()
        onNodeWithText("New List", useUnmergedTree = true).assertDoesNotExist()

        onNode(hasScrollAction()).performScrollToIndex(10)
        waitForIdle()
        onNodeWithText("New List", useUnmergedTree = true).assertExists()
    }
}
