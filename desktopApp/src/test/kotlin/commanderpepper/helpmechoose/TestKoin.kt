package commanderpepper.helpmechoose

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import commanderpepper.helpmechoose.data.di.DataModule
import commanderpepper.helpmechoose.data.local.HMCListDatabase
import commanderpepper.helpmechoose.data.settings.SETTINGS_FILE_NAME
import commanderpepper.helpmechoose.data.settings.settingsDataStore
import commanderpepper.helpmechoose.domain.di.DomainModule
import commanderpepper.helpmechoose.ui.module.HMCUIModule
import org.koin.core.context.startKoin
import org.koin.dsl.module
import java.io.File
import kotlin.io.path.createTempDirectory

/**
 * Starts the app's Koin modules with [database] in place of the real one, and settings in a new
 * temporary folder, so tests never read or change the user's real lists or settings.
 */
fun startTestKoin(database: HMCListDatabase) {
    val settingsDir = createTempDirectory("hmc-settings").toFile().apply { deleteOnExit() }
    startKoin {
        modules(
            HMCUIModule,
            DomainModule,
            DataModule,
            module {
                single<HMCListDatabase> { database }
                single<DataStore<Preferences>> {
                    settingsDataStore(File(settingsDir, SETTINGS_FILE_NAME).absolutePath)
                }
            }
        )
    }
}
