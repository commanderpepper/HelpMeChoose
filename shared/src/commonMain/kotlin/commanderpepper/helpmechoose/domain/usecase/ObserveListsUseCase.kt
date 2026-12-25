package commanderpepper.helpmechoose.domain.usecase

import commanderpepper.helpmechoose.domain.model.ChoiceList
import commanderpepper.helpmechoose.domain.repository.ChoiceListRepository
import kotlinx.coroutines.flow.Flow

/** All saved lists, updated as lists are added or deleted. */
class ObserveListsUseCase(private val repository: ChoiceListRepository) {
    operator fun invoke(): Flow<List<ChoiceList>> = repository.observeLists()
}
