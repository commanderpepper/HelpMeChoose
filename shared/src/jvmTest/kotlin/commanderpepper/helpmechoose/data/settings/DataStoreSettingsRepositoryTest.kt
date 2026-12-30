package commanderpepper.helpmechoose.data.settings

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import commanderpepper.helpmechoose.domain.model.ExportSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import okio.Path.Companion.toPath
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class DataStoreSettingsRepositoryTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val file: File by lazy { File(folder.root, SETTINGS_FILE_NAME) }

    /**
     * Opens the settings file with its own scope, so a test can close it ([Job.cancel]) and open
     * the file again: DataStore allows only one open instance of a file at a time.
     */
    private fun open(job: Job): DataStoreSettingsRepository = DataStoreSettingsRepository(
        PreferenceDataStoreFactory.createWithPath(
            scope = CoroutineScope(Dispatchers.IO + job),
            produceFile = { file.absolutePath.toPath() }
        )
    )

    @Test
    fun `a new file numbers items`() = runTest {
        val job = Job()
        val repository = open(job)

        assertEquals(ExportSettings(numberItems = true), repository.observeExportSettings().first())
        job.cancel()
    }

    @Test
    fun `turning numbering off is read back`() = runTest {
        val job = Job()
        val repository = open(job)

        repository.setNumberItems(false)

        assertEquals(ExportSettings(numberItems = false), repository.observeExportSettings().first())
        job.cancel()
    }

    @Test
    fun `the choice is kept in the file for the next time the app opens`() = runTest {
        val first = Job()
        open(first).setNumberItems(false)
        first.cancel()
        first.join()

        val second = Job()
        assertEquals(ExportSettings(numberItems = false), open(second).observeExportSettings().first())
        second.cancel()
    }
}
