package tv.trakt.trakt.core.billing.usecases

import android.content.Context
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.PurchasesUpdatedListener

private const val PLAY_STORE_PACKAGE = "tv.trakt.trakt"

internal class CreateBillingClientUseCase(
    private val appContext: Context,
) {
    val isPlayStoreBuild: Boolean
        get() = appContext.packageName == PLAY_STORE_PACKAGE

    fun create(listener: PurchasesUpdatedListener): BillingClient {
        return BillingClient.newBuilder(appContext)
            .setListener(listener)
            .enableAutoServiceReconnection()
            .enablePendingPurchases(
                PendingPurchasesParams.newBuilder()
                    .enableOneTimeProducts()
                    .build(),
            )
            .build()
    }
}
