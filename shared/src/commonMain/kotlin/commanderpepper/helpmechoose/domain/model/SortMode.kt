package commanderpepper.helpmechoose.domain.model

/** Which pairs a sort asks. */
enum class SortMode {
    /** Every pair, overwriting earlier answers as they're given again. */
    START_OVER,

    /**
     * Only pairs not answered yet. Lists made before unanswered pairs were stored separately have
     * none left to ask, because their unanswered pairs read as "Neither".
     */
    RESUME
}
