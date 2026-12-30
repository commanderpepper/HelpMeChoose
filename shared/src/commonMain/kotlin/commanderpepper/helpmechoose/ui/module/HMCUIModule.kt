package commanderpepper.helpmechoose.ui.module

import commanderpepper.helpmechoose.ui.detail.HMCDetailViewModel
import commanderpepper.helpmechoose.ui.edit.HMCEditListViewModel
import commanderpepper.helpmechoose.ui.home.HMCHomeViewModel
import commanderpepper.helpmechoose.ui.newlist.HMCNewListViewModel
import commanderpepper.helpmechoose.ui.settings.HMCSettingsViewModel
import commanderpepper.helpmechoose.ui.sort.HMCSortViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/** The ViewModels. Their use cases come from the domain module. */
val HMCUIModule = module {
    viewModel { HMCHomeViewModel(observeRankedLists = get(), deleteListUseCase = get()) }
    viewModel { HMCNewListViewModel(createList = get()) }
    viewModel { HMCSettingsViewModel(observeExportSettings = get(), setNumberItemsUseCase = get()) }
    viewModel { HMCDetailViewModel(savedStateHandle = get(), observeRankedList = get(), observeExportSettings = get()) }
    viewModel { HMCEditListViewModel(savedStateHandle = get(), observeRankedList = get(), updateList = get()) }
    viewModel {
        HMCSortViewModel(
            savedStateHandle = get(),
            startSort = get(),
            clearAnswers = get(),
            answerComparison = get()
        )
    }
}