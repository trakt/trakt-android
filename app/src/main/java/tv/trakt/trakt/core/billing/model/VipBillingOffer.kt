package tv.trakt.trakt.core.billing.model

enum class VipBillingOffer(
    val id: String,
) {
    MonthlyStandard(
        id = "monthly-standard",
    ),
    MonthlyStandardTrial(
        id = "1-month-free-trial",
    ),
}
