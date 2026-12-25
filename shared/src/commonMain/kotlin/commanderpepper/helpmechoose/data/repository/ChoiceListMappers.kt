package commanderpepper.helpmechoose.data.repository

import commanderpepper.helpmechoose.database.model.HMCLists
import commanderpepper.helpmechoose.database.model.HMCListsValues
import commanderpepper.helpmechoose.database.model.Relation
import commanderpepper.helpmechoose.domain.model.Answer
import commanderpepper.helpmechoose.domain.model.ChoiceList
import commanderpepper.helpmechoose.domain.model.Comparison

// Converts between Room's rows and the domain models. Room classes don't go past this file.

internal fun HMCLists.toDomain(): ChoiceList = ChoiceList(id = id, name = name)

internal fun ChoiceList.toEntity(): HMCLists = HMCLists(id = id, name = name)

internal fun HMCListsValues.toDomain(): Comparison = Comparison(
    first = key1,
    second = key2,
    answer = when (relation) {
        Relation.GREATER -> Answer.FIRST
        Relation.LESS -> Answer.SECOND
        // Lists made before UNANSWERED existed stored unanswered pairs as EQUAL too, so for
        // them "Neither" and "not answered yet" look the same
        Relation.EQUAL -> Answer.NEITHER
        Relation.UNANSWERED -> null
    }
)

internal fun Comparison.toEntity(listId: String): HMCListsValues = HMCListsValues(
    id = listId,
    key1 = first,
    key2 = second,
    relation = when (answer) {
        Answer.FIRST -> Relation.GREATER
        Answer.SECOND -> Relation.LESS
        Answer.NEITHER -> Relation.EQUAL
        null -> Relation.UNANSWERED
    }
)
