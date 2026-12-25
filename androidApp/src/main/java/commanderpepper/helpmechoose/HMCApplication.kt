package commanderpepper.helpmechoose

import android.app.Application
import commanderpepper.helpmechoose.database.module.HMCDatabaseModule
import commanderpepper.helpmechoose.domain.di.DomainModule
import commanderpepper.helpmechoose.ui.module.HMCUIModule
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class HMCApplication: Application() {
    override fun onCreate() {
        super.onCreate()

        // Init Koin
        startKoin {
            androidContext(this@HMCApplication)
            modules(HMCUIModule, DomainModule, HMCDatabaseModule)
        }
    }
}