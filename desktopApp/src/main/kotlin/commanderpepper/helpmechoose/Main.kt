package commanderpepper.helpmechoose

import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import commanderpepper.helpmechoose.database.module.HMCDatabaseModule
import commanderpepper.helpmechoose.domain.di.DomainModule
import commanderpepper.helpmechoose.ui.App
import commanderpepper.helpmechoose.ui.module.HMCUIModule
import org.jetbrains.compose.resources.decodeToImageBitmap
import org.koin.core.context.startKoin
import java.awt.Dimension

fun main() {
    startKoin {
        modules(HMCUIModule, DomainModule, HMCDatabaseModule)
    }

    val icon = BitmapPainter(
        Thread.currentThread().contextClassLoader
            .getResourceAsStream("icon.png")!!
            .use { it.readBytes() }
            .decodeToImageBitmap()
    )

    application {
        val backShortcuts = remember { DesktopBackShortcuts() }
        Window(
            onCloseRequest = ::exitApplication,
            title = "Help Me Choose",
            icon = icon,
            // Phone-like proportions: the screens were designed for a narrow, tall window
            state = rememberWindowState(size = DpSize(480.dp, 800.dp)),
            onKeyEvent = backShortcuts::onKeyEvent
        ) {
            window.minimumSize = Dimension(360, 560)
            backShortcuts.Content {
                App()
            }
        }
    }
}
