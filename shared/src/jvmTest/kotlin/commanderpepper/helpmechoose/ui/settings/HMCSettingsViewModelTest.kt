package commanderpepper.helpmechoose.ui.settings

import commanderpepper.helpmechoose.domain.FakeSettingsRepository
import commanderpepper.helpmechoose.domain.model.ExportSettings
import commanderpepper.helpmechoose.domain.usecase.ObserveExportSettingsUseCase
import commanderpepper.helpmechoose.domain.usecase.SetNumberItemsUseCase
import commanderpepper.helpmechoose.ui.MainDispatcherRule
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class HMCSettingsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val settings = FakeSettingsRepository()

    // Built in the test, once the rule has replaced the main dispatcher its scope runs on
    private val viewModel by lazy {
        HMCSettingsViewModel(
            observeExportSettings = ObserveExportSettingsUseCase(settings),
            setNumberItemsUseCase = SetNumberItemsUseCase(settings)
        )
    }

    private suspend fun current(): ExportSettings = viewModel.exportSettings.filterNotNull().first()

    @Test
    fun `shows the saved settings`() = runTest {
        settings.exportSettings.value = ExportSettings(numberItems = false)

        assertEquals(ExportSettings(numberItems = false), current())
    }

    @Test
    fun `turning numbering off saves it`() = runTest {
        viewModel.setNumberItems(false)

        assertEquals(ExportSettings(numberItems = false), settings.exportSettings.value)
        assertEquals(ExportSettings(numberItems = false), current())
    }
}
