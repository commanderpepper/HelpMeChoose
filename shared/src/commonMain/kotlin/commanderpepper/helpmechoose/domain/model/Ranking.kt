package commanderpepper.helpmechoose.domain.model

/** One item of a list with its points. The top three get a trophy. */
data class RankedItem(
    val name: String,
    val points: Int,
    val trophy: Trophy?
)

/** A list with its items ranked, highest points first. */
data class RankedList(
    val list: ChoiceList,
    val items: List<RankedItem>
)

/** Trophy for the top three items; the UI picks the icon and colour. */
enum class Trophy { GOLD, SILVER, BRONZE }
