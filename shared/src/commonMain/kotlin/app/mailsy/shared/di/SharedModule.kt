package app.mailsy.shared.di

import app.mailsy.shared.data.FakeMailProvider
import app.mailsy.shared.data.MailProvider
import app.mailsy.shared.vm.InboxViewModel
import org.koin.core.context.startKoin
import org.koin.dsl.KoinAppDeclaration
import org.koin.dsl.module

val sharedModule = module {
    single<MailProvider> { FakeMailProvider() }
    factory { InboxViewModel(provider = get()) }
}

fun initKoin(appDeclaration: KoinAppDeclaration = {}) = startKoin {
    appDeclaration()
    modules(sharedModule)
}

/** Convenience entry point for Swift / iOS. */
fun initKoinIos() = initKoin {}
