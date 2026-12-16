package tv.trakt.trakt.common.analytics.experiments

enum class ExperimentVariant(
    val value: String,
) {
    Control("control"),
    Test("test"),
}

fun ExperimentVariant.toAnalyticsValue(experiment: Experiment): String {
    return "${experiment.value}:$value"
}
