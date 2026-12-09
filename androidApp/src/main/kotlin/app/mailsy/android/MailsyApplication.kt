package app.mailsy.android

import android.app.Application
import app.mailsy.shared.di.initKoin
import org.koin.android.ext.koin.androidContext

class MailsyApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        initKoin {
            androidContext(this@MailsyApplication)
        }
    }
}
