package commanderpepper.helpmechoose.ui.sort

import androidx.lifecycle.SavedStateHandle
import commanderpepper.helpmechoose.domain.FakeChoiceListRepository
import commanderpepper.helpmechoose.domain.model.Answer
import commanderpepper.helpmechoose.domain.model.ChoiceList
import commanderpepper.helpmechoose.domain.model.Comparison
import commanderpepper.helpmechoose.domain.model.RankedItem
import commanderpepper.helpmechoose.domain.model.Trophy
import commanderpepper.helpmechoose.domain.usecase.AnswerComparisonUseCase
import commanderpepper.helpmechoose.domain.usecase.ClearAnswersUseCase
import commanderpepper.helpmechoose.domain.usecase.StartSortUseCase
import commanderpepper.helpmechoose.ui.MainDispatcherRule
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class HMCSortViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeChoiceListRepository()

    private suspend fun createList(vararg items: String) {
        val pairs = mutableListOf<Comparison>()
        for (i in items.indices) for (j in i + 1 until items.size) pairs += Comparison(items[i], items[j], null)
        repository.saveNewList(ChoiceList(id = LIST_ID, name = "Snacks"), pairs)
    }

    private fun viewModel(resume: Boolean = false) = HMCSortViewModel(
        savedStateHandle = SavedStateHandle(mapOf("listId" to LIST_ID, "resume" to resume)),
        startSort = StartSortUseCase(repository),
        clearAnswers = ClearAnswersUseCase(repository),
        answerComparison = AnswerComparisonUseCase(repository)
    )

    /** The pair on screen, or null if the state isn't showing one. */
    private fun HMCSortUIState.pair(): Pair<String, String>? =
        (this as? HMCSortUIState.Success)?.hmcSortUI?.let { it.keyOne to it.keyTwo }

    private fun pair(keyOne: String, keyTwo: String) = keyOne to keyTwo

    @Test
    fun `each pair is shown once, in order, then sorting is done`() = runTest {
        createList("Chips", "Cookies", "Pretzels")
        val viewModel = viewModel()

        viewModel.hmcSortUIState.first { it.pair() == pair("Chips", "Cookies") }
        viewModel.answer("Chips", "Cookies", Answer.FIRST)

        viewModel.hmcSortUIState.first { it.pair() == pair("Chips", "Pretzels") }
        viewModel.answer("Chips", "Pretzels", Answer.FIRST)

        viewModel.hmcSortUIState.first { it.pair() == pair("Cookies", "Pretzels") }
        viewModel.answer("Cookies", "Pretzels", Answer.SECOND)

        viewModel.hmcSortUIState.first { it == HMCSortUIState.DoneSorting }
    }

    @Test
    fun `answers are saved`() = runTest {
        createList("Chips", "Cookies")
        val viewModel = viewModel()
        viewModel.hmcSortUIState.first { it.pair() == pair("Chips", "Cookies") }

        viewModel.answer("Chips", "Cookies", Answer.SECOND)
        viewModel.hmcSortUIState.first { it == HMCSortUIState.DoneSorting }

        assertEquals(listOf(Comparison("Chips", "Cookies", Answer.SECOND)), repository.storedComparisons(LIST_ID))
    }

    @Test
    fun `a quick second tap on the same pair is ignored, so no pair is skipped`() = runTest {
        createList("Chips", "Cookies", "Pretzels")
        val viewModel = viewModel()
        viewModel.hmcSortUIState.first { it.pair() == pair("Chips", "Cookies") }

        // Two taps on the pair that was on screen, before the screen showed the next one
        viewModel.answer("Chips", "Cookies", Answer.FIRST)
        viewModel.answer("Chips", "Cookies", Answer.SECOND)

        // The second tap didn't answer anything: the next pair is still waiting, unanswered
        assertEquals(pair("Chips", "Pretzels"), viewModel.hmcSortUIState.value.pair())
        assertEquals(
            listOf(
                Comparison("Chips", "Cookies", Answer.FIRST),
                Comparison("Chips", "Pretzels", null),
                Comparison("Cookies", "Pretzels", null)
            ),
            repository.storedComparisons(LIST_ID)
        )
    }

    @Test
    fun `sorting again starts over with every pair`() = runTest {
        createList("Chips", "Cookies")
        repository.saveAnswer(LIST_ID, Comparison("Chips", "Cookies", Answer.FIRST))

        val state = viewModel().hmcSortUIState.first { it != HMCSortUIState.Loading }

        assertEquals(pair("Chips", "Cookies"), state.pair())
    }

    @Test
    fun `a list with no pairs finishes immediately`() = runTest {
        repository.saveNewList(ChoiceList(id = LIST_ID, name = "Empty"), emptyList())

        val state = viewModel().hmcSortUIState.first { it != HMCSortUIState.Loading }

        assertEquals(HMCSortUIState.DoneSorting, state)
    }

    private val HMCSortUIState.ranking get() = (this as HMCSortUIState.Success).ranking

    @Test
    fun `the live ranking starts with every item on 0, ignoring older saved answers`() = runTest {
        createList("Chips", "Cookies", "Pretzels")
        repository.saveAnswer(LIST_ID, Comparison("Chips", "Cookies", Answer.SECOND))

        val state = viewModel().hmcSortUIState.first { it is HMCSortUIState.Success }

        assertEquals(setOf("Chips", "Cookies", "Pretzels"), state.ranking.map { it.name }.toSet())
        assertEquals(listOf(0, 0, 0), state.ranking.map { it.points })
    }

    @Test
    fun `the live ranking moves with each answer`() = runTest {
        createList("Chips", "Cookies", "Pretzels")
        val viewModel = viewModel()
        viewModel.hmcSortUIState.first { it.pair() == pair("Chips", "Cookies") }

        viewModel.answer("Chips", "Cookies", Answer.FIRST)
        val afterOne = viewModel.hmcSortUIState.first { it.pair() == pair("Chips", "Pretzels") }.ranking
        assertEquals(RankedItem("Chips", 1, Trophy.GOLD), afterOne.first())
        assertEquals(RankedItem("Cookies", -1, Trophy.BRONZE), afterOne.last())

        viewModel.answer("Chips", "Pretzels", Answer.SECOND)
        val afterTwo = viewModel.hmcSortUIState.first { it.pair() == pair("Cookies", "Pretzels") }.ranking
        assertEquals(
            mapOf("Chips" to 0, "Cookies" to -1, "Pretzels" to 1),
            afterTwo.associate { it.name to it.points }
        )
        assertEquals("Pretzels", afterTwo.first().name)
    }

    @Test
    fun `starting over keeps the old answers until the first new one, then clears them`() = runTest {
        createList("Chips", "Cookies", "Pretzels")
        repository.saveAnswer(LIST_ID, Comparison("Chips", "Cookies", Answer.FIRST))
        repository.saveAnswer(LIST_ID, Comparison("Chips", "Pretzels", Answer.FIRST))
        val viewModel = viewModel()
        viewModel.hmcSortUIState.first { it.pair() == pair("Chips", "Cookies") }

        // Opened but nothing answered: leaving now would keep the old results
        assertEquals(2, repository.storedComparisons(LIST_ID).count { it.answer != null })

        viewModel.answer("Chips", "Cookies", Answer.SECOND)
        viewModel.hmcSortUIState.first { it.pair() == pair("Chips", "Pretzels") }
        viewModel.answer("Chips", "Pretzels", Answer.NEITHER)
        viewModel.hmcSortUIState.first { it.pair() == pair("Cookies", "Pretzels") }

        // Only this sort's answers are left, so leaving now can be continued later
        assertEquals(
            listOf(
                Comparison("Chips", "Cookies", Answer.SECOND),
                Comparison("Chips", "Pretzels", Answer.NEITHER),
                Comparison("Cookies", "Pretzels", null)
            ),
            repository.storedComparisons(LIST_ID)
        )
    }

    @Test
    fun `continuing asks only the unanswered pairs and keeps the answers so far`() = runTest {
        createList("Chips", "Cookies", "Pretzels")
        repository.saveAnswer(LIST_ID, Comparison("Chips", "Cookies", Answer.FIRST))
        val viewModel = viewModel(resume = true)

        // The first pair was answered before, so it starts at the second, ranking included
        val first = viewModel.hmcSortUIState.first { it is HMCSortUIState.Success }
        assertEquals(pair("Chips", "Pretzels"), first.pair())
        assertEquals(mapOf("Chips" to 1, "Cookies" to -1, "Pretzels" to 0), first.ranking.associate { it.name to it.points })

        viewModel.answer("Chips", "Pretzels", Answer.SECOND)
        viewModel.hmcSortUIState.first { it.pair() == pair("Cookies", "Pretzels") }
        viewModel.answer("Cookies", "Pretzels", Answer.FIRST)
        viewModel.hmcSortUIState.first { it == HMCSortUIState.DoneSorting }

        assertEquals(
            listOf(
                Comparison("Chips", "Cookies", Answer.FIRST),
                Comparison("Chips", "Pretzels", Answer.SECOND),
                Comparison("Cookies", "Pretzels", Answer.FIRST)
            ),
            repository.storedComparisons(LIST_ID)
        )
    }

    private val HMCSortUIState.countdown get() = (this as HMCSortUIState.Success).let { it.pairsLeft to it.progress }

    @Test
    fun `starting over counts down every pair while the progress fills`() = runTest {
        createList("Chips", "Cookies", "Pretzels")
        val viewModel = viewModel()

        assertEquals(3 to 0f, viewModel.hmcSortUIState.first { it.pair() == pair("Chips", "Cookies") }.countdown)
        viewModel.answer("Chips", "Cookies", Answer.FIRST)
        assertEquals(2 to 1f / 3, viewModel.hmcSortUIState.first { it.pair() == pair("Chips", "Pretzels") }.countdown)
        viewModel.answer("Chips", "Pretzels", Answer.FIRST)
        assertEquals(1 to 2f / 3, viewModel.hmcSortUIState.first { it.pair() == pair("Cookies", "Pretzels") }.countdown)

        viewModel.answer("Cookies", "Pretzels", Answer.FIRST)
        viewModel.hmcSortUIState.first { it == HMCSortUIState.DoneSorting }
    }

    @Test
    fun `continuing counts only the pairs left, with the progress already part filled`() = runTest {
        createList("Chips", "Cookies", "Pretzels")
        repository.saveAnswer(LIST_ID, Comparison("Chips", "Cookies", Answer.FIRST))

        val state = viewModel(resume = true).hmcSortUIState.first { it is HMCSortUIState.Success }

        assertEquals(2 to 1f / 3, state.countdown)
    }

    private companion object {
        const val LIST_ID = "list-1"
    }
}
