package commanderpepper.helpmechoose.data.settings

import commanderpepper.helpmechoose.domain.model.ExportSettings
import commanderpepper.helpmechoose.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/**
 * The default for every setting. There's no settings screen yet, so nothing can change them; a
 * stored implementation can take this one's place in DataModule once there is.
 */
class DefaultSettingsRepository : SettingsRepository {
    override fun observeExportSettings(): Flow<ExportSettings> = flowOf(ExportSettings())
}
