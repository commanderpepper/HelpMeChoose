package commanderpepper.helpmechoose.data.di

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import commanderpepper.helpmechoose.data.local.DATABASE_FILE_NAME
import commanderpepper.helpmechoose.data.local.HMCListDatabase
import commanderpepper.helpmechoose.data.settings.SETTINGS_FILE_NAME
import commanderpepper.helpmechoose.data.settings.settingsDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import org.koin.core.module.Module
import org.koin.dsl.module
import java.io.File

internal actual val platformDatabaseModule: Module = module {
    single<HMCListDatabase> {
        val file = File(appDataDirectory(), DATABASE_FILE_NAME)
        file.parentFile.mkdirs()
        Room.databaseBuilder<HMCListDatabase>(name = file.absolutePath)
            .setDriver(BundledSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.IO)
            .build()
    }

    single<DataStore<Preferences>> {
        val file = File(appDataDirectory(), SETTINGS_FILE_NAME)
        file.parentFile.mkdirs()
        settingsDataStore(file.absolutePath)
    }
}

/**
 * The per-user app-data folder for HelpMeChoose:
 * - Windows: `%APPDATA%\HelpMeChoose`
 * - macOS: `~/Library/Application Support/HelpMeChoose`
 * - Linux and others: `$XDG_DATA_HOME/HelpMeChoose`, or `~/.local/share/HelpMeChoose`
 */
internal fun appDataDirectory(): File {
    val home = System.getProperty("user.home")
    val os = System.getProperty("os.name").lowercase()
    val base = when {
        os.startsWith("windows") -> System.getenv("APPDATA") ?: "$home\\AppData\\Roaming"
        os.startsWith("mac") -> "$home/Library/Application Support"
        else -> System.getenv("XDG_DATA_HOME") ?: "$home/.local/share"
    }
    return File(base, APP_DATA_FOLDER)
}

private const val APP_DATA_FOLDER = "HelpMeChoose"
