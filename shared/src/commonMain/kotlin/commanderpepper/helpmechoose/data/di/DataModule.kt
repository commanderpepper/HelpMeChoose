package commanderpepper.helpmechoose.data.di

import commanderpepper.helpmechoose.data.local.HMCListDatabase
import commanderpepper.helpmechoose.data.repository.ChoiceListRepositoryImpl
import commanderpepper.helpmechoose.data.settings.DataStoreSettingsRepository
import commanderpepper.helpmechoose.domain.repository.ChoiceListRepository
import commanderpepper.helpmechoose.domain.repository.SettingsRepository
import org.koin.core.module.Module
import org.koin.dsl.module

/** Provides a [HMCListDatabase] and the settings DataStore, each kept where the current platform keeps app data. */
internal expect val platformDatabaseModule: Module

/** The data layer: the database for this platform, the repository over it, and the settings. */
val DataModule = module {
    includes(platformDatabaseModule)

    single { get<HMCListDatabase>().hmcDao() }

    single<ChoiceListRepository> { ChoiceListRepositoryImpl(dao = get()) }

    single<SettingsRepository> { DataStoreSettingsRepository(dataStore = get()) }
}
