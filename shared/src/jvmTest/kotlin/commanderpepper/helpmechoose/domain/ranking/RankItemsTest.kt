package commanderpepper.helpmechoose.domain.ranking

import commanderpepper.helpmechoose.domain.model.Answer
import commanderpepper.helpmechoose.domain.model.Comparison
import commanderpepper.helpmechoose.domain.model.RankedItem
import commanderpepper.helpmechoose.domain.model.Trophy
import org.junit.Assert.assertEquals
import org.junit.Test

class RankItemsTest {

    @Test
    fun `the preferred item gains a point and the other loses one`() {
        val ranked = rankItems(
            listOf(
                Comparison("Chips", "Cookies", Answer.FIRST),    // Chips +1, Cookies -1
                Comparison("Chips", "Pretzels", Answer.FIRST),   // Chips +1, Pretzels -1
                Comparison("Cookies", "Pretzels", Answer.SECOND) // Pretzels +1, Cookies -1
            )
        )

        assertEquals(
            listOf("Chips" to 2, "Pretzels" to 0, "Cookies" to -2),
            ranked.map { it.name to it.points }
        )
    }

    @Test
    fun `neither and unanswered change nothing`() {
        val ranked = rankItems(
            listOf(Comparison("Chips", "Cookies", Answer.NEITHER), Comparison("Chips", "Pretzels", null))
        )

        assertEquals(listOf(0, 0, 0), ranked.map { it.points })
    }

    @Test
    fun `top three get gold, silver and bronze, the rest get none`() {
        val ranked = rankItems(
            listOf(
                Comparison("A", "B", Answer.FIRST),
                Comparison("A", "C", Answer.FIRST),
                Comparison("A", "D", Answer.FIRST),
                Comparison("B", "C", Answer.FIRST),
                Comparison("B", "D", Answer.FIRST),
                Comparison("C", "D", Answer.FIRST)
            )
        )

        assertEquals(
            listOf(
                RankedItem("A", 3, Trophy.GOLD),
                RankedItem("B", 1, Trophy.SILVER),
                RankedItem("C", -1, Trophy.BRONZE),
                RankedItem("D", -3, null)
            ),
            ranked
        )
    }

    @Test
    fun `ties come out in reverse order of first appearance`() {
        val ranked = rankItems(
            listOf(Comparison("A", "B", null), Comparison("A", "C", null), Comparison("B", "C", null))
        )

        assertEquals(listOf("C", "B", "A"), ranked.map { it.name })
    }

    @Test
    fun `no comparisons ranks nothing`() {
        assertEquals(emptyList<RankedItem>(), rankItems(emptyList()))
    }
}
