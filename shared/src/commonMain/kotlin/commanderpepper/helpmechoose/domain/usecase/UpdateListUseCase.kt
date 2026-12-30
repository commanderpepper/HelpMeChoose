package commanderpepper.helpmechoose.domain.usecase

import commanderpepper.helpmechoose.domain.model.Answer
import commanderpepper.helpmechoose.domain.model.ChoiceList
import commanderpepper.helpmechoose.domain.model.Comparison
import commanderpepper.helpmechoose.domain.model.ListProblem
import commanderpepper.helpmechoose.domain.repository.ChoiceListRepository
import commanderpepper.helpmechoose.domain.validation.NewListInput
import commanderpepper.helpmechoose.domain.validation.findListProblem
import kotlinx.coroutines.flow.first

/**
 * One item of a list being edited: [original] is its saved name, or null if it was added in this
 * edit, and [text] what it's called now.
 */
data class EditedItem(val original: String?, val text: String)

/**
 * Checks an edited list the same way as a new one, then saves its name and items in one go.
 *
 * Items are matched by [EditedItem.original], not by text, so a renamed item keeps its answers, even
 * when two items swap names. A pair with an added item starts unanswered, and a removed item's pairs
 * (and the points they gave) go with it. Blank items are dropped, the same as removing them.
 */
class UpdateListUseCase(private val repository: ChoiceListRepository) {
    suspend operator fun invoke(listId: String, name: String, items: List<EditedItem>): UpdateListResult {
        val kept = items.map { it.copy(text = it.text.trim()) }.filter { it.text.isNotEmpty() }
        val input = NewListInput.of(name, kept.map { it.text })
        findListProblem(input)?.let { return UpdateListResult.Invalid(it) }
        repository.observeList(listId).first() ?: return UpdateListResult.Missing

        val answers: Map<Pair<String, String>, Answer?> = repository.observeComparisons(listId).first()
            .associate { (it.first to it.second) to it.answer }
        val pairs = kept.indices.flatMap { i ->
            (i + 1 until kept.size).map { j -> pairOf(kept[i], kept[j], answers) }
        }
        repository.saveEditedList(ChoiceList(id = listId, name = input.name), pairs)
        return UpdateListResult.Updated
    }

    // An old pair keeps its answer and which item comes first; a new one is unanswered, earlier item first
    private fun pairOf(a: EditedItem, b: EditedItem, answers: Map<Pair<String, String>, Answer?>): Comparison {
        val oldA = a.original
        val oldB = b.original
        return when {
            oldA != null && oldB != null && (oldA to oldB) in answers ->
                Comparison(first = a.text, second = b.text, answer = answers.getValue(oldA to oldB))
            oldA != null && oldB != null && (oldB to oldA) in answers ->
                Comparison(first = b.text, second = a.text, answer = answers.getValue(oldB to oldA))
            else -> Comparison(first = a.text, second = b.text, answer = null)
        }
    }
}

sealed interface UpdateListResult {
    data object Updated : UpdateListResult
    data class Invalid(val problem: ListProblem) : UpdateListResult
    /** The list was deleted before the edit was saved. */
    data object Missing : UpdateListResult
}
