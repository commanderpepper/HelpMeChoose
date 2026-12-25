package commanderpepper.helpmechoose.domain.model

/** Why a new list can't be saved. */
enum class ListProblem {
    NO_NAME_AND_NO_ITEMS,
    NO_NAME,
    NO_ITEMS,
    ONLY_ONE_ITEM,

    /** The same item twice (ignoring case), which would make a list compare an item with itself. */
    DUPLICATE_ITEMS
}
