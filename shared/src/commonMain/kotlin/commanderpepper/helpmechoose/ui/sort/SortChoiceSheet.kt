package commanderpepper.helpmechoose.ui.sort

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import commanderpepper.helpmechoose.domain.model.SortProgress
import commanderpepper.helpmechoose.resources.Res
import commanderpepper.helpmechoose.resources.continue_sorting
import commanderpepper.helpmechoose.resources.sort_list
import commanderpepper.helpmechoose.resources.sort_progress
import commanderpepper.helpmechoose.resources.start_over
import commanderpepper.helpmechoose.resources.start_over_note
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/**
 * Asks whether to continue a sort that was left part way through, or start over. Shown when Sort is
 * tapped on a partly sorted list.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SortChoiceSheet(
    listName: String,
    progress: SortProgress,
    onContinue: () -> Unit,
    onStartOver: () -> Unit,
    onDismiss: () -> Unit
) {
    // Opens straight to full height: the sheet is short, so a half-open state would only get in the way
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )
    val scope = rememberCoroutineScope()
    // Slide the sheet away first, then close it and act
    val choose = { action: () -> Unit ->
        scope.launch { sheetState.hide() }.invokeOnCompletion {
            onDismiss()
            action()
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(text = stringResource(Res.string.sort_list, listName), style = MaterialTheme.typography.titleLarge)
            Text(
                text = stringResource(Res.string.sort_progress, progress.answered, progress.total),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(modifier = Modifier.fillMaxWidth(), onClick = { choose(onContinue) }) {
                Text(text = stringResource(Res.string.continue_sorting))
            }
            OutlinedButton(modifier = Modifier.fillMaxWidth(), onClick = { choose(onStartOver) }) {
                Text(text = stringResource(Res.string.start_over))
            }
            Text(
                text = stringResource(Res.string.start_over_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
