package commanderpepper.helpmechoose.database.module

import androidx.room.Room
import commanderpepper.helpmechoose.database.room.DATABASE_FILE_NAME
import commanderpepper.helpmechoose.database.room.HMCListDatabase
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

// No driver is set, so Android keeps using the platform's SQLite, as before the move.
internal actual val platformDatabaseModule: Module = module {
    single<HMCListDatabase> {
        Room.databaseBuilder<HMCListDatabase>(
            context = androidContext(),
            name = DATABASE_FILE_NAME
        ).build()
    }
}
