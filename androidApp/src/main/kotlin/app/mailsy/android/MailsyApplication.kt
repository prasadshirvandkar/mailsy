package app.mailsy.android

import android.app.Application
import android.os.Build
import app.mailsy.android.data.KeystoreCredentialStore
import app.mailsy.shared.data.FakeMailProvider
import app.mailsy.shared.data.MailTmProvider
import app.mailsy.shared.di.initKoin
import app.mailsy.shared.vm.InboxViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

class MailsyApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        initKoin {
            androidContext(this@MailsyApplication)
            modules(androidModule)
        }
    }
}

/**
 * Overrides the shared defaults: burners are kept in the Keystore-backed store so they survive
 * restarts, and a real phone starts on the live mail.tm server while the emulator keeps the
 * sample inbox (the same split the iOS app makes between device and simulator).
 */
private val androidModule = module {
    single { MailTmProvider(KeystoreCredentialStore(get()), "https://api.mail.tm") }
    single {
        InboxViewModel(
            fakeProvider = get<FakeMailProvider>(),
            liveProvider = get<MailTmProvider>(),
            startWithRealMailTm = !isEmulator(),
        )
    }
}

private fun isEmulator(): Boolean =
    Build.FINGERPRINT.startsWith("generic") ||
        Build.FINGERPRINT.contains("emulator") ||
        Build.HARDWARE == "ranchu" ||
        Build.HARDWARE == "goldfish" ||
        Build.PRODUCT.contains("sdk")
