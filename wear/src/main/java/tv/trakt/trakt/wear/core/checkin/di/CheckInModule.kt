package tv.trakt.trakt.wear.core.checkin.di

import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import tv.trakt.trakt.wear.core.checkin.CheckInViewModel
import tv.trakt.trakt.wear.core.checkin.data.WearCheckInRepository

internal val checkInModule = module {
    singleOf(::WearCheckInRepository)
    viewModelOf(::CheckInViewModel)
}
