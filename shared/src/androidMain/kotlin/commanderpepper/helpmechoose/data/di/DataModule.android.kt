package commanderpepper.helpmechoose.data.di

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.room.Room
import commanderpepper.helpmechoose.data.local.DATABASE_FILE_NAME
import commanderpepper.helpmechoose.data.local.HMCListDatabase
import commanderpepper.helpmechoose.data.settings.SETTINGS_FILE_NAME
import commanderpepper.helpmechoose.data.settings.settingsDataStore
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module
import java.io.File

// No driver is set, so Android keeps using the platform's SQLite, as before the move.
internal actual val platformDatabaseModule: Module = module {
    single<HMCListDatabase> {
        Room.databaseBuilder<HMCListDatabase>(
            context = androidContext(),
            name = DATABASE_FILE_NAME
        ).build()
    }

    single<DataStore<Preferences>> {
        settingsDataStore(File(androidContext().filesDir, SETTINGS_FILE_NAME).absolutePath)
    }
}
