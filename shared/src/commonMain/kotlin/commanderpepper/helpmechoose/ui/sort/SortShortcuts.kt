package commanderpepper.helpmechoose.ui.sort

import androidx.compose.foundation.focusable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import commanderpepper.helpmechoose.domain.model.Answer

/** Whether Sort answers to the number keys: 1 for the left item, 2 for the right, 3 for neither. Desktop only. */
internal expect val sortShortcutsEnabled: Boolean

/** The answer a key stands for, top row or number pad, or null if it isn't a shortcut. */
internal fun KeyEvent.sortShortcutAnswer(): Answer? {
    if (isAltPressed || isCtrlPressed || isShiftPressed || isMetaPressed) return null
    return when (key) {
        Key.One, Key.NumPad1 -> Answer.FIRST
        Key.Two, Key.NumPad2 -> Answer.SECOND
        Key.Three, Key.NumPad3 -> Answer.NEITHER
        else -> null
    }
}

/**
 * Makes the screen take focus and answer to the shortcut keys. Keys from anything focused inside it
 * (a button tabbed to) come here too. Holding a key down answers once, not once per key repeat, so
 * a held key can't run through several pairs.
 */
@Composable
internal fun Modifier.sortShortcuts(enabled: Boolean, onAnswer: (Answer) -> Unit): Modifier {
    if (!enabled) return this
    val currentOnAnswer by rememberUpdatedState(onAnswer)
    val focusRequester = remember { FocusRequester() }
    val held = remember { mutableSetOf<Key>() }
    LaunchedEffect(focusRequester) { focusRequester.requestFocus() }
    return this
        .onKeyEvent { event ->
            val answer = event.sortShortcutAnswer() ?: return@onKeyEvent false
            when (event.type) {
                KeyEventType.KeyDown -> {
                    if (held.add(event.key)) currentOnAnswer(answer)
                    true
                }

                KeyEventType.KeyUp -> {
                    held.remove(event.key)
                    true
                }

                else -> false
            }
        }
        .focusRequester(focusRequester)
        .focusable()
}
