package commanderpepper.helpmechoose.domain.validation

import commanderpepper.helpmechoose.domain.model.ListProblem

/**
 * The name and items a new list would be saved with: whitespace trimmed, blank items dropped.
 * Validation and saving both use this, so what's checked is what's saved.
 */
data class NewListInput(val name: String, val items: List<String>) {
    companion object {
        fun of(name: String, items: List<String>) = NewListInput(
            name = name.trim(),
            items = items.map { it.trim() }.filter { it.isNotEmpty() }
        )
    }
}

/** Two items count as the same if they match ignoring case and surrounding spaces. */
fun itemKey(item: String): String = item.trim().lowercase()

/** Why this list can't be saved, or null if it can. */
fun findListProblem(input: NewListInput): ListProblem? = when {
    input.name.isEmpty() && input.items.isEmpty() -> ListProblem.NO_NAME_AND_NO_ITEMS
    input.name.isEmpty() -> ListProblem.NO_NAME
    input.items.isEmpty() -> ListProblem.NO_ITEMS
    input.items.size == 1 -> ListProblem.ONLY_ONE_ITEM
    input.items.distinctBy(::itemKey).size < input.items.size -> ListProblem.DUPLICATE_ITEMS
    else -> null
}
