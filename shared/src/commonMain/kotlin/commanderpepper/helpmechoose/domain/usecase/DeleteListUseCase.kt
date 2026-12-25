package commanderpepper.helpmechoose.domain.usecase

import commanderpepper.helpmechoose.domain.repository.ChoiceListRepository

/** Deletes a list and all its pairs. */
class DeleteListUseCase(private val repository: ChoiceListRepository) {
    suspend operator fun invoke(listId: String) {
        repository.deleteList(listId)
    }
}
