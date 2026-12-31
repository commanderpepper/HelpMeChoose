package commanderpepper.helpmechoose.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import commanderpepper.helpmechoose.AppInfo
import commanderpepper.helpmechoose.domain.model.ExportSettings
import commanderpepper.helpmechoose.resources.Res
import commanderpepper.helpmechoose.resources.about
import commanderpepper.helpmechoose.resources.app_description
import commanderpepper.helpmechoose.resources.app_name
import commanderpepper.helpmechoose.resources.ic_open_in_new
import commanderpepper.helpmechoose.resources.number_items
import commanderpepper.helpmechoose.resources.number_items_detail
import commanderpepper.helpmechoose.resources.options
import commanderpepper.helpmechoose.resources.privacy
import commanderpepper.helpmechoose.resources.privacy_note
import commanderpepper.helpmechoose.resources.source_code
import commanderpepper.helpmechoose.resources.version
import commanderpepper.helpmechoose.ui.BottomInsets
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** Widest the settings get: on a wide window's right pane, rows past this would be hard to read. */
private val MaxSettingsWidth = 600.dp

/** Settings: the Options section (what can be changed), then About (what the app is). */
@Composable
fun HMCSettingsUI(
    modifier: Modifier = Modifier,
    viewModel: HMCSettingsViewModel = koinViewModel<HMCSettingsViewModel>()
) {
    val exportSettings by viewModel.exportSettings.collectAsStateWithLifecycle()
    HMCSettingsUI(
        modifier = modifier,
        exportSettings = exportSettings,
        onNumberItemsChange = viewModel::setNumberItems,
        version = AppInfo.VERSION,
        sourceCodeUrl = AppInfo.SOURCE_CODE_URL
    )
}

@Composable
fun HMCSettingsUI(
    modifier: Modifier = Modifier,
    exportSettings: ExportSettings?,
    onNumberItemsChange: (Boolean) -> Unit,
    version: String,
    sourceCodeUrl: String
) {
    val uriHandler = LocalUriHandler.current
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = MaxSettingsWidth)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(BottomInsets)
                .padding(vertical = 8.dp)
        ) {
            SectionHeader(Res.string.options)
            // Left out until the setting is read, so the switch doesn't flick from its default
            if (exportSettings != null) {
                ListItem(
                    modifier = Modifier.toggleable(
                        value = exportSettings.numberItems,
                        role = Role.Switch,
                        onValueChange = onNumberItemsChange
                    ),
                    supportingContent = { Text(text = stringResource(Res.string.number_items_detail)) },
                    // The whole row is the switch, so the Switch itself only shows it
                    trailingContent = { Switch(checked = exportSettings.numberItems, onCheckedChange = null) }
                ) {
                    Text(text = stringResource(Res.string.number_items))
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            SectionHeader(Res.string.about)
            ListItem(
                supportingContent = { Text(text = stringResource(Res.string.app_description)) }
            ) {
                Text(text = stringResource(Res.string.app_name))
            }
            ListItem { Text(text = stringResource(Res.string.version, version)) }
            ListItem(
                supportingContent = { Text(text = stringResource(Res.string.privacy_note)) }
            ) {
                Text(text = stringResource(Res.string.privacy))
            }
            ListItem(
                modifier = Modifier.clickable(role = Role.Button) { uriHandler.openUri(sourceCodeUrl) },
                supportingContent = { Text(text = sourceCodeUrl.removePrefix("https://")) },
                trailingContent = {
                    // Says the row opens the browser; the row's text already names it
                    Icon(painter = painterResource(Res.drawable.ic_open_in_new), contentDescription = null)
                }
            ) {
                Text(text = stringResource(Res.string.source_code))
            }
        }
    }
}

@Composable
private fun SectionHeader(title: StringResource) {
    Text(
        modifier = Modifier
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .semantics { heading() },
        text = stringResource(title),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary
    )
}

@Preview
@Composable
fun HMCSettingsUIPreview() {
    HMCSettingsUI(
        exportSettings = ExportSettings(numberItems = true),
        onNumberItemsChange = {},
        version = "3.0.0",
        sourceCodeUrl = "https://github.com/commanderpepper/HelpMeChoose"
    )
}
