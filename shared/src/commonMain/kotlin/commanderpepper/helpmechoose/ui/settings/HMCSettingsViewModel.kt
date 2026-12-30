package commanderpepper.helpmechoose.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import commanderpepper.helpmechoose.domain.model.ExportSettings
import commanderpepper.helpmechoose.domain.usecase.ObserveExportSettingsUseCase
import commanderpepper.helpmechoose.domain.usecase.SetNumberItemsUseCase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Settings: the options, read from and saved to the settings repository. */
class HMCSettingsViewModel(
    observeExportSettings: ObserveExportSettingsUseCase,
    private val setNumberItemsUseCase: SetNumberItemsUseCase
) : ViewModel() {

    /** The export options, or null until they're read, so the switch doesn't flick from its default. */
    val exportSettings: StateFlow<ExportSettings?> = observeExportSettings()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun setNumberItems(numberItems: Boolean) {
        viewModelScope.launch { setNumberItemsUseCase(numberItems) }
    }
}
