package commanderpepper.helpmechoose

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerButton
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.navigationevent.DirectNavigationEventInput
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner

/**
 * Desktop back shortcuts: Alt+Left and the mouse's back side button.
 *
 * Esc isn't here because Compose already treats it as Back in every window, once the app and any
 * open dialog have passed on it. These shortcuts go down that same path, the window's navigation
 * event dispatcher, so Navigation and any back handler treat all three the same way.
 */
class DesktopBackShortcuts {
    private val input = DirectNavigationEventInput()
    private var connected = false

    /** For `Window(onKeyEvent = …)`, which only sees keys the app didn't use. */
    fun onKeyEvent(event: KeyEvent): Boolean {
        if (!event.isBackShortcut()) return false
        goBack()
        return true
    }

    /** Wraps the window's content: connects to the window's dispatcher and listens for the mouse's back button. */
    @OptIn(ExperimentalComposeUiApi::class)
    @Composable
    fun Content(content: @Composable () -> Unit) {
        val dispatcher = LocalNavigationEventDispatcherOwner.current?.navigationEventDispatcher
        DisposableEffect(dispatcher) {
            dispatcher?.addInput(input)
            connected = dispatcher != null
            onDispose {
                dispatcher?.removeInput(input)
                connected = false
            }
        }
        Box(
            Modifier
                .fillMaxSize()
                .onPointerEvent(PointerEventType.Press) { event ->
                    if (event.button == PointerButton.Back) goBack()
                }
        ) {
            content()
        }
    }

    // With nothing to go back to (the home screen), the dispatcher does nothing
    private fun goBack() {
        if (connected) input.backCompleted()
    }
}

/** Alt+Left, the back shortcut in browsers and File Explorer. */
internal fun KeyEvent.isBackShortcut(): Boolean =
    type == KeyEventType.KeyDown && key == Key.DirectionLeft &&
        isAltPressed && !isCtrlPressed && !isShiftPressed && !isMetaPressed
