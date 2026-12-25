package commanderpepper.helpmechoose.ui.home

import commanderpepper.helpmechoose.domain.model.RankedItem
import commanderpepper.helpmechoose.domain.model.SortProgress

/**
 * A list on the home screen. [topItems] holds its top three items, shown when the card is expanded;
 * [progress] decides whether Sort offers to continue.
 */
data class HMCItem(
    val id: String,
    val name: String,
    val topItems: List<RankedItem> = emptyList(),
    val progress: SortProgress = SortProgress(answered = 0, total = 0)
)
