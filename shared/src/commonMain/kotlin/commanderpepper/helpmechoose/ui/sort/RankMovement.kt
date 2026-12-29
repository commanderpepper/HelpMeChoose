package commanderpepper.helpmechoose.ui.sort

import commanderpepper.helpmechoose.domain.model.RankedItem

/** Which way an item's row moved in the live ranking after an answer. */
enum class RankMovement { UP, DOWN }

/**
 * Compares two rankings and returns the items whose row changed, keyed by name. An item that rose
 * moved [RankMovement.UP]; one that fell moved [RankMovement.DOWN]. Items that kept their row, or
 * that aren't in both rankings, are left out.
 */
fun rankMovements(previous: List<RankedItem>, current: List<RankedItem>): Map<String, RankMovement> {
    val previousRows = previous.withIndex().associate { (row, item) -> item.name to row }
    return buildMap {
        current.forEachIndexed { row, item ->
            val previousRow = previousRows[item.name] ?: return@forEachIndexed
            when {
                row < previousRow -> put(item.name, RankMovement.UP)
                row > previousRow -> put(item.name, RankMovement.DOWN)
            }
        }
    }
}
