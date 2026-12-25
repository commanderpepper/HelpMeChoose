package commanderpepper.helpmechoose.domain.usecase

import commanderpepper.helpmechoose.domain.model.Answer
import commanderpepper.helpmechoose.domain.model.Comparison
import commanderpepper.helpmechoose.domain.repository.ChoiceListRepository

/** Saves the user's answer to one pair, replacing any earlier answer. */
class AnswerComparisonUseCase(private val repository: ChoiceListRepository) {
    suspend operator fun invoke(listId: String, comparison: Comparison, answer: Answer) {
        repository.saveAnswer(listId, comparison.copy(answer = answer))
    }
}
