package commanderpepper.helpmechoose.domain.di

import commanderpepper.helpmechoose.domain.FakeChoiceListRepository
import commanderpepper.helpmechoose.domain.repository.ChoiceListRepository
import commanderpepper.helpmechoose.domain.usecase.AnswerComparisonUseCase
import commanderpepper.helpmechoose.domain.usecase.CreateListUseCase
import commanderpepper.helpmechoose.domain.usecase.DeleteListUseCase
import commanderpepper.helpmechoose.domain.usecase.ClearAnswersUseCase
import commanderpepper.helpmechoose.domain.usecase.StartSortUseCase
import commanderpepper.helpmechoose.domain.usecase.ObserveRankedListsUseCase
import commanderpepper.helpmechoose.domain.usecase.ObserveRankedListUseCase
import org.junit.Test
import org.koin.dsl.koinApplication
import org.koin.dsl.module

class DomainModuleTest {

    @Test
    fun `every use case can be built from a repository`() {
        val koin = koinApplication {
            modules(DomainModule, module { single<ChoiceListRepository> { FakeChoiceListRepository() } })
        }.koin

        koin.get<ObserveRankedListsUseCase>()
        koin.get<ObserveRankedListUseCase>()
        koin.get<CreateListUseCase>()
        koin.get<StartSortUseCase>()
        koin.get<ClearAnswersUseCase>()
        koin.get<AnswerComparisonUseCase>()
        koin.get<DeleteListUseCase>()
    }
}
