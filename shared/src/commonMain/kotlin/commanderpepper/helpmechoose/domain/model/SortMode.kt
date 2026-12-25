package commanderpepper.helpmechoose.domain.model

/** Which pairs a sort asks. */
enum class SortMode {
    /**
     * Every pair, starting from no answers. The old answers are cleared when the first new one is
     * saved, so opening a sort and leaving straight away keeps the old results.
     */
    START_OVER,

    /**
     * Only pairs not answered yet, keeping the answers so far. Lists made before unanswered pairs
     * were stored separately have none left to ask, because their unanswered pairs read as "Neither".
     */
    RESUME
}

/**
 * What a sort works through: [pairs] is every pair of the list with the answers it starts from
 * (none when starting over), and [toAsk] the pairs still to ask, in order.
 */
data class SortSession(
    val pairs: List<Comparison>,
    val toAsk: List<Comparison>
)

/** How many of a list's pairs have an answer. */
data class SortProgress(val answered: Int, val total: Int) {
    /** Some pairs answered and some not: a sort was left part way through. */
    val isPartlySorted: Boolean get() = answered in 1 until total

    companion object {
        fun of(comparisons: List<Comparison>) =
            SortProgress(answered = comparisons.count { it.answer != null }, total = comparisons.size)
    }
}
