package commanderpepper.helpmechoose.ui.newlist

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import commanderpepper.helpmechoose.domain.transfer.parseItems
import commanderpepper.helpmechoose.domain.transfer.splitNameLine
import commanderpepper.helpmechoose.domain.validation.itemKey
import commanderpepper.helpmechoose.resources.Res
import commanderpepper.helpmechoose.resources.add
import commanderpepper.helpmechoose.resources.already_listed
import commanderpepper.helpmechoose.resources.cancel
import commanderpepper.helpmechoose.resources.import_hint
import commanderpepper.helpmechoose.resources.import_items
import commanderpepper.helpmechoose.resources.items_found
import commanderpepper.helpmechoose.resources.use_first_line_as_name
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Test tag for the import dialog's text box. */
const val IMPORT_TEXT_TAG = "import-text"

/**
 * Pasting or typing several items at once, separated by commas or one per line (see [parseItems]).
 * With two or more lines, the first can be used as the list's name instead, which reads a copied
 * list back in. [onImport] gets the items not already in [existingItems], and the name if chosen.
 */
@Composable
fun ImportItemsDialog(
    existingItems: List<String>,
    onDismiss: () -> Unit,
    onImport: (items: List<String>, name: String?) -> Unit
) {
    var text by rememberSaveable { mutableStateOf("") }
    var firstLineIsName by rememberSaveable { mutableStateOf(false) }

    val nameAndRest = splitNameLine(text)
    val name = if (firstLineIsName) nameAndRest?.first else null
    val found = parseItems(if (name != null) nameAndRest!!.second else text)
    val known = existingItems.map(::itemKey).toSet()
    val newItems = found.filterNot { itemKey(it) in known }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(Res.string.import_items)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    modifier = Modifier.fillMaxWidth().testTag(IMPORT_TEXT_TAG),
                    value = text,
                    onValueChange = { text = it },
                    placeholder = { Text(text = stringResource(Res.string.import_hint)) },
                    minLines = 4,
                    maxLines = 10,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
                )
                if (nameAndRest != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .toggleable(value = firstLineIsName, role = Role.Checkbox, onValueChange = { firstLineIsName = it }),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked = firstLineIsName, onCheckedChange = null)
                        Text(text = stringResource(Res.string.use_first_line_as_name), style = MaterialTheme.typography.bodyMedium)
                    }
                }
                if (text.isNotBlank()) {
                    val count = pluralStringResource(Res.plurals.items_found, found.size, found.size)
                    val repeats = found.size - newItems.size
                    Text(
                        text = if (repeats > 0) "$count, ${stringResource(Res.string.already_listed, repeats)}" else count,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            TextButton(enabled = newItems.isNotEmpty() || name != null, onClick = { onImport(newItems, name) }) {
                Text(text = stringResource(Res.string.add))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(text = stringResource(Res.string.cancel)) }
        }
    )
}
