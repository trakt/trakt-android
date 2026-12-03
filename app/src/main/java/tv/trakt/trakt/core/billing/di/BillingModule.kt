package tv.trakt.trakt.core.billing.di

import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import tv.trakt.trakt.core.billing.BillingViewModel
import tv.trakt.trakt.core.billing.analytics.VipUpsellImpressions
import tv.trakt.trakt.core.billing.usecases.CreateBillingClientUseCase
import tv.trakt.trakt.core.billing.usecases.GetVipUsageLimitsUseCase
import tv.trakt.trakt.core.billing.usecases.VerifyPurchaseUseCase

internal val billingModule = module {
    singleOf(::VipUpsellImpressions)

    factoryOf(::VerifyPurchaseUseCase)
    factoryOf(::GetVipUsageLimitsUseCase)
    factoryOf(::CreateBillingClientUseCase)

    viewModelOf(::BillingViewModel)
}
