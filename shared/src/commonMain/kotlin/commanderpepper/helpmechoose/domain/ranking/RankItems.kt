package commanderpepper.helpmechoose.domain.ranking

import commanderpepper.helpmechoose.domain.model.Answer
import commanderpepper.helpmechoose.domain.model.Comparison
import commanderpepper.helpmechoose.domain.model.RankedItem
import commanderpepper.helpmechoose.domain.model.Trophy

/**
 * Ranks a list's items from its comparisons, highest points first. For each answered pair the
 * preferred item gets a point and the other loses one; "Neither" and unanswered pairs change nothing.
 * The first three items get gold, silver and bronze.
 *
 * Pass the comparisons in the repository's order: tied items then come out in the same order every time.
 */
fun rankItems(comparisons: List<Comparison>): List<RankedItem> {
    val points = mutableMapOf<String, Int>()

    comparisons.forEach { comparison ->
        val change = when (comparison.answer) {
            Answer.FIRST -> 1
            Answer.SECOND -> -1
            Answer.NEITHER, null -> 0
        }
        points[comparison.first] = points.getOrElse(comparison.first) { 0 } + change
        points[comparison.second] = points.getOrElse(comparison.second) { 0 } - change
    }

    // Stable sort, then reversed: ties end up in reverse order of first appearance, as before
    return points.toList()
        .sortedBy { (_, itemPoints) -> itemPoints }
        .asReversed()
        .mapIndexed { index, (name, itemPoints) ->
            RankedItem(name = name, points = itemPoints, trophy = Trophy.entries.getOrNull(index))
        }
}
