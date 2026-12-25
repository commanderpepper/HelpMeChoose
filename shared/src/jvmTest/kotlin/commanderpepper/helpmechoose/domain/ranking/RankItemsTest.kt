package commanderpepper.helpmechoose.domain.ranking

import androidx.lifecycle.SavedStateHandle
import commanderpepper.helpmechoose.database.model.HMCLists
import commanderpepper.helpmechoose.database.model.HMCListsValues
import commanderpepper.helpmechoose.database.model.Relation
import commanderpepper.helpmechoose.domain.model.Answer
import commanderpepper.helpmechoose.domain.model.Comparison
import commanderpepper.helpmechoose.domain.model.RankedItem
import commanderpepper.helpmechoose.domain.model.Trophy
import commanderpepper.helpmechoose.ui.FakeHMCListDataSource
import commanderpepper.helpmechoose.ui.MainDispatcherRule
import commanderpepper.helpmechoose.ui.detail.HMCDetailUIState
import commanderpepper.helpmechoose.ui.detail.HMCDetailViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import kotlin.random.Random

class RankItemsTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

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

    /**
     * Ranks 50 random lists both ways, with this function and with the Detail screen's current scoring,
     * and expects the same names, points, order and trophies, ties included. Goes away in Phase 3 when
     * the Detail screen uses this function.
     */
    @Test
    fun `matches the Detail screen's current ranking exactly`() = runTest {
        val random = Random(seed = 2026)
        repeat(50) { round ->
            val items = (1..random.nextInt(2, 7)).map { "Item$it" }
            val relations = mutableListOf<Triple<String, String, Relation>>()
            for (i in items.indices) for (j in i + 1 until items.size) {
                relations += Triple(items[i], items[j], Relation.entries.random(random))
            }

            val dataSource = FakeHMCListDataSource()
            dataSource.saveHMCList(HMCLists(id = "list", name = "List"))
            relations.forEach { (one, two, relation) ->
                dataSource.insertValue(HMCListsValues(id = "list", key1 = one, key2 = two, relation = relation))
            }
            val detail = HMCDetailViewModel(SavedStateHandle(mapOf("listId" to "list")), dataSource)
            val expected = (detail.hmcDetailUIState.first { it is HMCDetailUIState.Success } as HMCDetailUIState.Success)
                .hmcDetailList.items.map { Triple(it.itemName, it.value, it.trophy?.name) }

            // Same order the repository gives: by first item, then second
            val comparisons = relations
                .sortedWith(compareBy({ it.first }, { it.second }))
                .map { (one, two, relation) ->
                    val answer = when (relation) {
                        Relation.GREATER -> Answer.FIRST
                        Relation.LESS -> Answer.SECOND
                        Relation.EQUAL -> Answer.NEITHER
                        Relation.UNANSWERED -> null
                    }
                    Comparison(one, two, answer)
                }
            val actual = rankItems(comparisons).map { Triple(it.name, it.points, it.trophy?.name) }

            assertEquals("Round $round", expected, actual)
        }
    }
}
