package commanderpepper.helpmechoose.domain.model

/** One pair of items from a list. [answer] is null until the user answers it. */
data class Comparison(
    val first: String,
    val second: String,
    val answer: Answer?
)

/** Which item of a [Comparison] the user preferred. */
enum class Answer { FIRST, SECOND, NEITHER }
