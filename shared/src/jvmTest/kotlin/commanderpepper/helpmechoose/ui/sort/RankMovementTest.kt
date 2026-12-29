package commanderpepper.helpmechoose.ui.sort

import commanderpepper.helpmechoose.domain.model.RankedItem
import org.junit.Test
import org.junit.Assert.assertEquals

class RankMovementTest {

    private fun ranking(vararg names: String) = names.map { RankedItem(name = it, points = 0, trophy = null) }

    @Test
    fun `an item that rises moves up and the items it passes move down`() {
        val movements = rankMovements(
            previous = ranking("Coffee", "Juice", "Tea"),
            current = ranking("Tea", "Coffee", "Juice")
        )

        assertEquals(
            mapOf("Tea" to RankMovement.UP, "Coffee" to RankMovement.DOWN, "Juice" to RankMovement.DOWN),
            movements
        )
    }

    @Test
    fun `items that keep their row are left out`() {
        val movements = rankMovements(
            previous = ranking("Coffee", "Juice", "Tea", "Water"),
            current = ranking("Juice", "Coffee", "Tea", "Water")
        )

        assertEquals(mapOf("Juice" to RankMovement.UP, "Coffee" to RankMovement.DOWN), movements)
    }

    @Test
    fun `an unchanged ranking has no movements`() {
        assertEquals(emptyMap<String, RankMovement>(), rankMovements(ranking("Coffee", "Tea"), ranking("Coffee", "Tea")))
    }

    @Test
    fun `items missing from either ranking are ignored`() {
        val movements = rankMovements(
            previous = ranking("Coffee", "Tea"),
            current = ranking("Juice", "Tea", "Coffee")
        )

        assertEquals(mapOf("Coffee" to RankMovement.DOWN), movements)
    }
}
