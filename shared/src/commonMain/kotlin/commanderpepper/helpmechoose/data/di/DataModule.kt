package commanderpepper.helpmechoose.data.di

import commanderpepper.helpmechoose.data.local.HMCListDatabase
import commanderpepper.helpmechoose.data.repository.ChoiceListRepositoryImpl
import commanderpepper.helpmechoose.data.settings.DefaultSettingsRepository
import commanderpepper.helpmechoose.domain.repository.ChoiceListRepository
import commanderpepper.helpmechoose.domain.repository.SettingsRepository
import org.koin.core.module.Module
import org.koin.dsl.module

/** Provides a [HMCListDatabase] built for the current platform. */
internal expect val platformDatabaseModule: Module

/** The data layer: the database for this platform, the repository over it, and the settings. */
val DataModule = module {
    includes(platformDatabaseModule)

    single { get<HMCListDatabase>().hmcDao() }

    single<ChoiceListRepository> { ChoiceListRepositoryImpl(dao = get()) }

    // Fixed defaults until there's a settings screen to change them
    single<SettingsRepository> { DefaultSettingsRepository() }
}
