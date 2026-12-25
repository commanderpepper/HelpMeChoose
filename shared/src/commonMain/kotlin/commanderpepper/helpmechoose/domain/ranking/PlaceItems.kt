package commanderpepper.helpmechoose.domain.ranking

import commanderpepper.helpmechoose.domain.model.Placing
import commanderpepper.helpmechoose.domain.model.RankedItem

/**
 * Groups ranked items into places: items on the same points share a place, and each place is one
 * more than the number of items ahead of it (1, 1, 3, 4 ...), as in the Olympics.
 *
 * Pass the items highest points first, as [rankItems] returns them; tied names keep that order.
 */
fun placeItems(items: List<RankedItem>): List<Placing> {
    val placings = mutableListOf<Placing>()
    var itemsAhead = 0
    for (item in items) {
        val last = placings.lastOrNull()
        if (last != null && last.points == item.points) {
            placings[placings.lastIndex] = last.copy(names = last.names + item.name)
        } else {
            placings += Placing(place = itemsAhead + 1, points = item.points, names = listOf(item.name))
        }
        itemsAhead++
    }
    return placings
}
