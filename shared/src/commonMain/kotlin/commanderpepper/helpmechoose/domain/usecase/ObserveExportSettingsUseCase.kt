package commanderpepper.helpmechoose.domain.usecase

import commanderpepper.helpmechoose.domain.model.ExportSettings
import commanderpepper.helpmechoose.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow

/** How lists are written out when copied, updated whenever the setting changes. */
class ObserveExportSettingsUseCase(private val repository: SettingsRepository) {
    operator fun invoke(): Flow<ExportSettings> = repository.observeExportSettings()
}
