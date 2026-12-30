package commanderpepper.helpmechoose.domain.usecase

import commanderpepper.helpmechoose.domain.repository.SettingsRepository

/** Turns numbering of copied items on or off. */
class SetNumberItemsUseCase(private val repository: SettingsRepository) {
    suspend operator fun invoke(numberItems: Boolean) {
        repository.setNumberItems(numberItems)
    }
}
