package commanderpepper.helpmechoose.domain.repository

import commanderpepper.helpmechoose.domain.model.ExportSettings
import kotlinx.coroutines.flow.Flow

/** The user's settings. Each comes as a Flow, so screens showing it update when it's changed. */
interface SettingsRepository {
    fun observeExportSettings(): Flow<ExportSettings>

    suspend fun setNumberItems(numberItems: Boolean)
}
