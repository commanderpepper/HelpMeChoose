package commanderpepper.helpmechoose.domain.usecase

import commanderpepper.helpmechoose.domain.model.ChoiceList
import commanderpepper.helpmechoose.domain.model.Comparison
import commanderpepper.helpmechoose.domain.model.ListProblem
import commanderpepper.helpmechoose.domain.repository.ChoiceListRepository
import kotlin.uuid.Uuid

/**
 * Checks a new list, then saves it with every pair of its items, all unanswered, in one go.
 *
 * @param newId makes the new list's id; tests pass a fixed one.
 */
class CreateListUseCase(
    private val repository: ChoiceListRepository,
    private val newId: () -> String = { Uuid.random().toString() }
) {
    suspend operator fun invoke(name: String, items: List<String>): CreateListResult {
        val problem = findProblem(name, items)
        if (problem != null) return CreateListResult.Invalid(problem)

        val list = ChoiceList(id = newId(), name = name)
        repository.saveNewList(list, pairsOf(items))
        return CreateListResult.Created(list.id)
    }

    private fun findProblem(name: String, items: List<String>): ListProblem? = when {
        name.isEmpty() && items.isEmpty() -> ListProblem.NO_NAME_AND_NO_ITEMS
        name.isEmpty() -> ListProblem.NO_NAME
        items.isEmpty() -> ListProblem.NO_ITEMS
        items.size == 1 -> ListProblem.ONLY_ONE_ITEM
        else -> null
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
