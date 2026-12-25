package commanderpepper.helpmechoose.ui.home

import commanderpepper.helpmechoose.domain.model.RankedItem

/** A list on the home screen. [topItems] holds its top three items, shown when the card is expanded. */
data class HMCItem(
    val id: String,
    val name: String,
    val topItems: List<RankedItem> = emptyList()
)
