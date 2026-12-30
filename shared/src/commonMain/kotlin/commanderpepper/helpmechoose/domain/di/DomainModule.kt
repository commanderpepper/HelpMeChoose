package commanderpepper.helpmechoose.domain.di

import commanderpepper.helpmechoose.domain.usecase.AnswerComparisonUseCase
import commanderpepper.helpmechoose.domain.usecase.CreateListUseCase
import commanderpepper.helpmechoose.domain.usecase.DeleteListUseCase
import commanderpepper.helpmechoose.domain.usecase.ClearAnswersUseCase
import commanderpepper.helpmechoose.domain.usecase.StartSortUseCase
import commanderpepper.helpmechoose.domain.usecase.ObserveRankedListsUseCase
import commanderpepper.helpmechoose.domain.usecase.ObserveRankedListUseCase
import commanderpepper.helpmechoose.domain.usecase.ObserveExportSettingsUseCase
import commanderpepper.helpmechoose.domain.usecase.SetNumberItemsUseCase
import commanderpepper.helpmechoose.domain.usecase.UpdateListUseCase
import org.koin.dsl.module

/** The use cases. They need a ChoiceListRepository and a SettingsRepository, which the data module provides. */
val DomainModule = module {
    factory { ObserveRankedListsUseCase(repository = get()) }
    factory { ObserveRankedListUseCase(repository = get()) }
    factory { CreateListUseCase(repository = get()) }
    factory { StartSortUseCase(repository = get()) }
    factory { ClearAnswersUseCase(repository = get()) }
    factory { AnswerComparisonUseCase(repository = get()) }
    factory { DeleteListUseCase(repository = get()) }
    factory { UpdateListUseCase(repository = get()) }
    factory { ObserveExportSettingsUseCase(repository = get()) }
    factory { SetNumberItemsUseCase(repository = get()) }
}
