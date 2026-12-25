package commanderpepper.helpmechoose.domain.model

/** Why a new list can't be saved. The UI turns each one into a message. */
enum class ListProblem {
    NO_NAME_AND_NO_ITEMS,
    NO_NAME,
    NO_ITEMS,
    ONLY_ONE_ITEM
}
