package commanderpepper.helpmechoose.domain.ranking

import commanderpepper.helpmechoose.domain.model.Placing
import commanderpepper.helpmechoose.domain.model.RankedItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaceItemsTest {

    private fun items(vararg pairs: Pair<String, Int>) = pairs.map { (name, points) -> RankedItem(name, points, null) }

    @Test
    fun `no ties gives one item per place`() {
        assertEquals(
            listOf(Placing(1, 2, listOf("Juice")), Placing(2, 0, listOf("Coffee")), Placing(3, -2, listOf("Tea"))),
            placeItems(items("Juice" to 2, "Coffee" to 0, "Tea" to -2))
        )
    }

    @Test
    fun `a tie for first shares it and skips second`() {
        assertEquals(
            listOf(
                Placing(1, 3, listOf("Juice", "Coffee")),
                Placing(3, 1, listOf("Tea")),
                Placing(4, -2, listOf("Water"))
            ),
            placeItems(items("Juice" to 3, "Coffee" to 3, "Tea" to 1, "Water" to -2))
        )
    }

    @Test
    fun `a tie further down skips the places it covers`() {
        assertEquals(
            listOf(1, 2, 2, 2, 5).distinct(),
            placeItems(items("A" to 4, "B" to 1, "C" to 1, "D" to 1, "E" to -7)).map { it.place }
        )
    }

    @Test
    fun `everyone on the same points shares first`() {
        assertEquals(
            listOf(Placing(1, 0, listOf("Cat", "Dog", "Fish"))),
            placeItems(items("Cat" to 0, "Dog" to 0, "Fish" to 0))
        )
    }

    @Test
    fun `no items gives no places`() {
        assertTrue(placeItems(emptyList()).isEmpty())
    }
}
