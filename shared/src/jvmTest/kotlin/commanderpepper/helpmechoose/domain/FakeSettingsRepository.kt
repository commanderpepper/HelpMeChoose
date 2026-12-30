package commanderpepper.helpmechoose.domain

import commanderpepper.helpmechoose.domain.model.ExportSettings
import commanderpepper.helpmechoose.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/** In-memory [SettingsRepository] that tests can change, as a settings screen would. */
class FakeSettingsRepository(exportSettings: ExportSettings = ExportSettings()) : SettingsRepository {

    val exportSettings = MutableStateFlow(exportSettings)

    override fun observeExportSettings(): Flow<ExportSettings> = exportSettings

    override suspend fun setNumberItems(numberItems: Boolean) {
        exportSettings.value = exportSettings.value.copy(numberItems = numberItems)
    }
}
