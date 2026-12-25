package commanderpepper.helpmechoose

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.waitUntilExactlyOneExists
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.test.withKeyDown
import commanderpepper.helpmechoose.domain.model.Answer
import commanderpepper.helpmechoose.domain.model.RankedItem
import commanderpepper.helpmechoose.ui.sort.HMCSortListUI
import commanderpepper.helpmechoose.ui.sort.HMCSortUI
import commanderpepper.helpmechoose.ui.sort.HMCSortUIState
import commanderpepper.helpmechoose.ui.sort.SortTags
import org.junit.Assert.assertEquals
import org.junit.Test

/** Sort's desktop shortcuts: 1 picks the left item, 2 the right, 3 neither. */
@OptIn(ExperimentalTestApi::class)
class SortShortcutsTest {

    private val answers = mutableListOf<Triple<String, String, Answer>>()

    private fun ComposeUiTest.showSort(showShortcuts: Boolean = true) {
        setContent {
            HMCSortListUI(
                hmcSortUIState = HMCSortUIState.Success(
                    hmcSortUI = HMCSortUI(listId = "1", keyOne = "Coffee", keyTwo = "Tea"),
                    ranking = listOf(RankedItem("Coffee", 0, null), RankedItem("Tea", 0, null))
                ),
                doneSorting = {},
                onButtonClick = { one, two, answer -> answers += Triple(one, two, answer) },
                showShortcuts = showShortcuts
            )
        }
    }

    private fun ComposeUiTest.press(key: Key) {
        onNodeWithTag(SortTags.SCREEN).performKeyInput { pressKey(key) }
        waitForIdle()
    }

    @Test
    fun `the screen takes focus so keys work without clicking first`() = runComposeUiTest {
        showSort()
        onNodeWithTag(SortTags.SCREEN).assertIsFocused()
    }

    @Test
    fun `hovering a button shows its shortcut`() = runComposeUiTest {
        showSort()
        onNode(hasText("Shortcut: 1")).assertDoesNotExist()

        onNode(hasText("Coffee") and hasClickAction()).performMouseInput { moveTo(center) }

        waitUntilExactlyOneExists(hasText("Shortcut: 1"))
    }

    @Test
    fun `1, 2 and 3 answer left, right and neither`() = runComposeUiTest {
        showSort()

        press(Key.One)
        press(Key.Two)
        press(Key.Three)

        assertEquals(
            listOf(
                Triple("Coffee", "Tea", Answer.FIRST),
                Triple("Coffee", "Tea", Answer.SECOND),
                Triple("Coffee", "Tea", Answer.NEITHER)
            ),
            answers
        )
    }

    @Test
    fun `the number pad works too`() = runComposeUiTest {
        showSort()

        press(Key.NumPad1)
        press(Key.NumPad2)
        press(Key.NumPad3)

        assertEquals(listOf(Answer.FIRST, Answer.SECOND, Answer.NEITHER), answers.map { it.third })
    }

    @Test
    fun `holding a key answers once`() = runComposeUiTest {
        showSort()

        onNodeWithTag(SortTags.SCREEN).performKeyInput {
            withKeyDown(Key.One) { advanceEventTime(2_000) }
        }
        waitForIdle()

        assertEquals(listOf(Answer.FIRST), answers.map { it.third })
    }

    @Test
    fun `the keys do nothing when shortcuts are off, as on Android`() = runComposeUiTest {
        showSort(showShortcuts = false)

        onRoot().performKeyInput { pressKey(Key.One) }
        waitForIdle()

        assertEquals(emptyList<Triple<String, String, Answer>>(), answers)
    }

    @Test
    fun `number keys with Ctrl, and other keys, do nothing`() = runComposeUiTest {
        showSort()

        onNodeWithTag(SortTags.SCREEN).performKeyInput { withKeyDown(Key.CtrlLeft) { pressKey(Key.One) } }
        press(Key.Four)
        press(Key.A)

        assertEquals(emptyList<Triple<String, String, Answer>>(), answers)
    }
}
