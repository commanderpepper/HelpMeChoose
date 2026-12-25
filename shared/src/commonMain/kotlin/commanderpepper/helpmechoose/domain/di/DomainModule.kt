package commanderpepper.helpmechoose.domain.di

import commanderpepper.helpmechoose.domain.usecase.AnswerComparisonUseCase
import commanderpepper.helpmechoose.domain.usecase.CreateListUseCase
import commanderpepper.helpmechoose.domain.usecase.DeleteListUseCase
import commanderpepper.helpmechoose.domain.usecase.GetComparisonsToAskUseCase
import commanderpepper.helpmechoose.domain.usecase.ObserveRankedListsUseCase
import commanderpepper.helpmechoose.domain.usecase.ObserveRankedListUseCase
import org.koin.dsl.module

/** The use cases. They need a ChoiceListRepository, which the data module provides. */
val DomainModule = module {
    factory { ObserveRankedListsUseCase(repository = get()) }
    factory { ObserveRankedListUseCase(repository = get()) }
    factory { CreateListUseCase(repository = get()) }
    factory { GetComparisonsToAskUseCase(repository = get()) }
    factory { AnswerComparisonUseCase(repository = get()) }
    factory { DeleteListUseCase(repository = get()) }
}
