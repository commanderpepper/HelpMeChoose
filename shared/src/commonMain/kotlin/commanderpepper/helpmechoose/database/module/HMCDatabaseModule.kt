package commanderpepper.helpmechoose.database.module

import commanderpepper.helpmechoose.data.repository.ChoiceListRepositoryImpl
import commanderpepper.helpmechoose.database.HMCListDataSource
import commanderpepper.helpmechoose.database.HMCListDataSourceImpl
import commanderpepper.helpmechoose.database.room.HMCListDatabase
import commanderpepper.helpmechoose.domain.repository.ChoiceListRepository
import org.koin.core.module.Module
import org.koin.dsl.module

/** Provides a [HMCListDatabase] built for the current platform. */
internal expect val platformDatabaseModule: Module

val HMCDatabaseModule = module {
    includes(platformDatabaseModule)

    single { get<HMCListDatabase>().hmcDao() }

    single<HMCListDataSource> { HMCListDataSourceImpl(hmcListDAO = get()) }

    single<ChoiceListRepository> { ChoiceListRepositoryImpl(dao = get()) }
}
