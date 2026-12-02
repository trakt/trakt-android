package tv.trakt.trakt.app.core.auth.di

import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import tv.trakt.trakt.app.core.auth.AuthViewModel
import tv.trakt.trakt.app.core.auth.usecases.GetDeviceCodeUseCase
import tv.trakt.trakt.app.core.auth.usecases.GetDeviceTokenUseCase
import tv.trakt.trakt.common.auth.TokenProvider
import tv.trakt.trakt.common.core.user.usecases.LoadUserProfileUseCase

internal val authModule = module {
    factoryOf(::GetDeviceCodeUseCase)

    factory {
        GetDeviceTokenUseCase(
            remoteSource = get(),
            tokenProvider = get<TokenProvider>(),
        )
    }

    factoryOf(::LoadUserProfileUseCase)

    viewModelOf(::AuthViewModel)
}
