package tv.trakt.trakt.core.summary.sentiment.model

import tv.trakt.trakt.helpers.collapsing.model.CollapsingKey

internal enum class RealityCheckSection(
    val collapsingKey: CollapsingKey,
) {
    RealStory(CollapsingKey.RealityCheckRealStory),
    Claims(CollapsingKey.RealityCheckClaims),
    People(CollapsingKey.RealityCheckPeople),
    Timeline(CollapsingKey.RealityCheckTimeline),
    LeftOut(CollapsingKey.RealityCheckLeftOut),
    Disputes(CollapsingKey.RealityCheckDisputes),
}
