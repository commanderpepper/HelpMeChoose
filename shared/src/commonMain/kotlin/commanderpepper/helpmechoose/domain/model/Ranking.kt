package commanderpepper.helpmechoose.domain.model

/** One item of a list with its points. The top three get a trophy. */
data class RankedItem(
    val name: String,
    val points: Int,
    val trophy: Trophy?
)

/** A list with its items ranked, highest points first, and how far it's been sorted. */
data class RankedList(
    val list: ChoiceList,
    val items: List<RankedItem>,
    val progress: SortProgress = SortProgress(answered = 0, total = 0)
)

/**
 * A place in the final standings, shared by every item on the same points. Places are numbered
 * Olympic style: two items tied for 1st means the next is 3rd, and there's no 2nd.
 */
data class Placing(
    val place: Int,
    val points: Int,
    val names: List<String>
)

/** Trophy for the top three items; the UI picks the icon and colour. */
enum class Trophy { GOLD, SILVER, BRONZE }
