package commanderpepper.helpmechoose.domain.usecase

import commanderpepper.helpmechoose.domain.model.ChoiceList
import commanderpepper.helpmechoose.domain.model.Comparison
import commanderpepper.helpmechoose.domain.model.ListProblem
import commanderpepper.helpmechoose.domain.repository.ChoiceListRepository
import commanderpepper.helpmechoose.domain.validation.NewListInput
import commanderpepper.helpmechoose.domain.validation.findListProblem
import kotlin.uuid.Uuid

/**
 * Checks a new list, then saves it with every pair of its items, all unanswered, in one go. The
 * name and items are trimmed and blank items dropped first (see [NewListInput]).
 *
 * @param newId makes the new list's id; tests pass a fixed one.
 */
class CreateListUseCase(
    private val repository: ChoiceListRepository,
    private val newId: () -> String = { Uuid.random().toString() }
) {
    suspend operator fun invoke(name: String, items: List<String>): CreateListResult {
        val input = NewListInput.of(name, items)
        val problem = findListProblem(input)
        if (problem != null) return CreateListResult.Invalid(problem)

        val list = ChoiceList(id = newId(), name = input.name)
        repository.saveNewList(list, pairsOf(input.items))
        return CreateListResult.Created(list.id)
    }

    // Each item paired with every item after it, in the order they were added
    private fun pairsOf(items: List<String>): List<Comparison> =
        items.indices.flatMap { i ->
            (i + 1 until items.size).map { j -> Comparison(first = items[i], second = items[j], answer = null) }
        }
}

sealed interface CreateListResult {
    data class Created(val listId: String) : CreateListResult
    data class Invalid(val problem: ListProblem) : CreateListResult
}
