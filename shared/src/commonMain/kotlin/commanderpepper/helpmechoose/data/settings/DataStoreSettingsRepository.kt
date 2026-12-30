package commanderpepper.helpmechoose.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import commanderpepper.helpmechoose.domain.model.ExportSettings
import commanderpepper.helpmechoose.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import okio.Path.Companion.toPath

/** File name of the settings, kept next to the database on each platform. */
const val SETTINGS_FILE_NAME = "settings.preferences_pb"

/** The settings file at [path]. Only make one per file: DataStore allows a single instance of each. */
fun settingsDataStore(path: String): DataStore<Preferences> =
    PreferenceDataStoreFactory.createWithPath(produceFile = { path.toPath() })

/** [SettingsRepository] saved in a DataStore file. A setting never changed reads as its default. */
class DataStoreSettingsRepository(private val dataStore: DataStore<Preferences>) : SettingsRepository {

    override fun observeExportSettings(): Flow<ExportSettings> =
        dataStore.data.map { preferences ->
            ExportSettings(numberItems = preferences[NUMBER_ITEMS] ?: ExportSettings().numberItems)
        }

    override suspend fun setNumberItems(numberItems: Boolean) {
        dataStore.edit { it[NUMBER_ITEMS] = numberItems }
    }

    private companion object {
        val NUMBER_ITEMS = booleanPreferencesKey("number_items")
    }
}
