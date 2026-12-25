package commanderpepper.helpmechoose.data.di

import commanderpepper.helpmechoose.data.local.HMCListDatabase
import commanderpepper.helpmechoose.data.repository.ChoiceListRepositoryImpl
import commanderpepper.helpmechoose.domain.repository.ChoiceListRepository
import org.koin.core.module.Module
import org.koin.dsl.module

/** Provides a [HMCListDatabase] built for the current platform. */
internal expect val platformDatabaseModule: Module

/** The data layer: the database for this platform and the repository over it. */
val DataModule = module {
    includes(platformDatabaseModule)

    single { get<HMCListDatabase>().hmcDao() }

    single<ChoiceListRepository> { ChoiceListRepositoryImpl(dao = get()) }
}
