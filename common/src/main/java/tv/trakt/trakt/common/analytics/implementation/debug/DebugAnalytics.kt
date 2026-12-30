package tv.trakt.trakt.common.analytics.implementation.debug

import timber.log.Timber
import tv.trakt.trakt.common.analytics.Analytics

internal class DebugAnalytics(
    override val reactions: Analytics.Reactions,
    override val ratings: Analytics.Ratings,
    override val comments: Analytics.Comments,
    override val progress: Analytics.Progress,
    override val trivia: Analytics.Trivia,
    override val playback: Analytics.Playback,
    override val lists: Analytics.Lists,
    override val today: Analytics.Today,
    override val mixtape: Analytics.Mixtape,
    override val vip: Analytics.Vip,
) : Analytics {
    override fun setUserId(userId: String?) {
        Timber.d("setUserId: %s", userId)
    }

    override fun setUserProperty(
        key: String,
        value: String?,
    ) {
        Timber.d("setUserProperty: key=%s, value=%s", key, value)
    }

    override fun logScreenView(screenName: String) {
        Timber.d("logScreenView: screenName=%s", screenName)
    }

    override fun logUserLogin(source: String) {
        Timber.d("logUserLogin: source=%s", source.lowercase())
    }

    override fun logUserLogout() {
        Timber.d("logUserLogout")
    }

    override fun logNotificationPermission(granted: Boolean) {
        Timber.d("logNotificationPermission: granted=%s", granted)
    }

    override fun logMediaMode(mode: String) {
        Timber.d("logMediaMode: mode=%s", mode.lowercase())
    }

    override fun logMediaModeClick(mode: String) {
        Timber.d("logMediaModeClick: mode=%s", mode.lowercase())
    }

    override fun logShareArrival(
        type: String,
        result: String,
    ) {
        Timber.d("logShareArrival: type=%s, result=%s", type, result)
    }

    override fun logSearch(mode: String) {
        Timber.d("logSearch: mode=%s", mode)
    }

    override fun logNoteAdd(type: String) {
        Timber.d("logNoteAdd: type=%s", type)
    }

    override fun logNoteEdit(type: String) {
        Timber.d("logNoteEdit: type=%s", type)
    }

    override fun logNoteDelete(type: String) {
        Timber.d("logNoteDelete: type=%s", type)
    }

    override fun logVipGate(feature: String) {
        Timber.d("logVipGate: feature=%s", feature)
    }

    override fun logVipUpgrade(
        plan: String,
        source: String,
        flow: String,
    ) {
        Timber.d("logVipUpgrade: plan=%s, source=%s, flow=%s", plan, source, flow)
    }

    override fun logVipUpsell(source: String) {
        Timber.d("logVipUpsell: source=%s", source)
    }

    override fun logShare(
        source: String,
        type: String?,
        method: String?,
        experiment: String?,
    ) {
        Timber.d("logShare: source=%s, type=%s, method=%s, experiment=%s", source, type, method, experiment)
    }

    override fun logShareOpen(
        source: String,
        type: String?,
    ) {
        Timber.d("logShareOpen: source=%s, type=%s", source, type)
    }

    override fun logSharePrompt(
        source: String,
        type: String?,
    ) {
        Timber.d("logSharePrompt: source=%s, type=%s", source, type)
    }

    override fun logFollow(action: String) {
        Timber.d("logFollow: action=%s", action)
    }

    override fun logFollowPerson(
        action: String,
        source: String,
    ) {
        Timber.d("logFollowPerson: action=%s, source=%s", action, source)
    }

    override fun logHidePerson(
        action: String,
        source: String,
    ) {
        Timber.d("logHidePerson: action=%s, source=%s", action, source)
    }

    override fun logGettingStartedStart(done: Int) {
        Timber.d("logGettingStartedStart: done=%d", done)
    }

    override fun logGettingStartedOpen(
        done: Int,
        total: Int,
    ) {
        Timber.d("logGettingStartedOpen: done=%d, total=%d", done, total)
    }

    override fun logGettingStartedSkip(
        step: String,
        action: String,
    ) {
        Timber.d("logGettingStartedSkip: step=%s, action=%s", step, action)
    }

    override fun logGettingStartedStep(
        step: String,
        source: String,
    ) {
        Timber.d("logGettingStartedStep: step=%s, source=%s", step, source)
    }

    override fun logGettingStartedEnd(
        outcome: String,
        skipped: Int,
    ) {
        Timber.d("logGettingStartedEnd: outcome=%s, skipped=%d", outcome, skipped)
    }

    override fun logBlock(blocked: Boolean) {
        Timber.d("logBlock: blocked=%s", blocked)
    }

    override fun logTheme(theme: String) {
        Timber.d("logTheme: theme=%s", theme)
    }

    override fun logCoverImage(mediaType: String) {
        Timber.d("logCoverImage: mediaType=%s", mediaType)
    }

    override fun logSettings(settings: String) {
        Timber.d("logSettings: settings=%s", settings)
    }

    override fun logCalendarPeriod(action: String) {
        Timber.d("logCalendarPeriod: action=%s", action)
    }

    override fun logRecommendedMode(
        source: String,
        mode: String,
    ) {
        Timber.d("logRecommendedMode: source=%s, mode=%s", source, mode)
    }

    override fun logFilter(
        id: String,
        set: Boolean,
        mode: String,
    ) {
        Timber.d("logFilter: id=%s, set=%s, mode=%s", id, set, mode)
    }

    override fun logLoginStart(source: String) {
        Timber.d("logLoginStart: source=%s", source)
    }

    override fun logLoginFailed(error: String) {
        Timber.d("logLoginFailed: error=%s", error)
    }

    override fun logStreamingService(
        action: String,
        service: String,
    ) {
        Timber.d("logStreamingService: action=%s, service=%s", action, service)
    }

    override fun logLightsaber(
        ignited: Boolean,
        mediaType: String,
    ) {
        Timber.d("logLightsaber: ignited=%s, mediaType=%s", ignited, mediaType)
    }

    override fun logReportOpen(type: String) {
        Timber.d("logReportOpen: type=%s", type)
    }

    override fun logOfflineQueued(type: String) {
        Timber.d("logOfflineQueued: type=%s", type)
    }

    override fun logOfflineReplayed(
        type: String,
        outcome: String,
    ) {
        Timber.d("logOfflineReplayed: type=%s, outcome=%s", type, outcome)
    }

    override fun logSpoilerReveal(type: String) {
        Timber.d("logSpoilerReveal: type=%s", type)
    }

    override fun logReport(
        type: String,
        reason: String,
        outcome: String,
    ) {
        Timber.d("logReport: type=%s, reason=%s, outcome=%s", type, reason, outcome)
    }

    override fun logDrilldown(
        source: String,
        type: String?,
    ) {
        Timber.d("logDrilldown: source=%s, type=%s", source, type)
    }

    override fun logSummaryDrilldown(
        source: String,
        type: String,
    ) {
        Timber.d("logSummaryDrilldown: source=%s, type=%s", source, type)
    }

    override fun logLink(
        source: String,
        target: String,
    ) {
        Timber.d("logLink: source=%s, target=%s", source, target)
    }

    override fun logBannerDismiss(
        id: String,
        value: String,
    ) {
        Timber.d("logBannerDismiss: id=%s, value=%s", id, value)
    }

    override fun logInsightsOpen(
        source: String,
        tab: String,
    ) {
        Timber.d("logInsightsOpen: source=%s, tab=%s", source, tab)
    }

    override fun logInsightsTab(tab: String) {
        Timber.d("logInsightsTab: tab=%s", tab)
    }

    override fun logLoreOpen(mediaType: String) {
        Timber.d("logLoreOpen: mediaType=%s", mediaType)
    }

    override fun logLoreTab(
        mediaType: String,
        tab: String,
    ) {
        Timber.d("logLoreTab: mediaType=%s, tab=%s", mediaType, tab)
    }

    override fun logRecapOpen() {
        Timber.d("logRecapOpen")
    }

    override fun logRecapTab(tab: String) {
        Timber.d("logRecapTab: tab=%s", tab)
    }

    override fun logEpisodeTab(tab: String) {
        Timber.d("logEpisodeTab: tab=%s", tab)
    }

    override fun logEpisodeSwitch() {
        Timber.d("logEpisodeSwitch")
    }

    override fun logRecapChapter() {
        Timber.d("logRecapChapter")
    }

    override fun logPersonEpisodes() {
        Timber.d("logPersonEpisodes")
    }

    override fun logAwardsOpen(
        source: String,
        type: String,
    ) {
        Timber.d("logAwardsOpen: source=%s, type=%s", source, type)
    }

    override fun logRelatedMode(
        source: String,
        mode: String,
    ) {
        Timber.d("logRelatedMode: source=%s, mode=%s", source, mode)
    }

    override fun logLoreReveal(mediaType: String) {
        Timber.d("logLoreReveal: mediaType=%s", mediaType)
    }

    override fun logSeasonalFilter(
        id: String,
        enabled: Boolean,
    ) {
        Timber.d("logSeasonalFilter: id=%s, enabled=%s", id, enabled)
    }
}

internal class DebugAnalyticsReactions : Analytics.Reactions {
    override fun logReactionAdd(
        reaction: String,
        source: String,
    ) {
        Timber.d("logReactionAdd: reaction=%s, source=%s", reaction.lowercase(), source.lowercase())
    }

    override fun logReactionRemove(source: String) {
        Timber.d("logReactionRemove: source=%s", source.lowercase())
    }

    override fun logMediaReactionAdd(
        reaction: String,
        mediaType: String,
        source: String?,
    ) {
        Timber.d(
            "logMediaReactionAdd: reaction=%s, mediaType=%s, source=%s",
            reaction.lowercase(),
            mediaType.lowercase(),
            source,
        )
    }

    override fun logMediaReactionRemove(
        reaction: String,
        mediaType: String,
        source: String?,
    ) {
        Timber.d(
            "logMediaReactionRemove: reaction=%s, mediaType=%s, source=%s",
            reaction.lowercase(),
            mediaType.lowercase(),
            source,
        )
    }
}

internal class DebugAnalyticsRatings : Analytics.Ratings {
    override fun logRatingAdd(
        rating: Int,
        mediaType: String,
        source: String?,
    ) {
        Timber.d("logRatingAdd: rating=%s, mediaType=%s, source=%s", rating, mediaType.lowercase(), source)
    }

    override fun logRatingRemove(
        mediaType: String,
        source: String?,
    ) {
        Timber.d("logRatingRemove: mediaType=%s, source=%s", mediaType.lowercase(), source)
    }

    override fun logRatingChange(
        rating: Int,
        mediaType: String,
        source: String?,
    ) {
        Timber.d("logRatingChange: rating=%d, mediaType=%s, source=%s", rating, mediaType.lowercase(), source)
    }

    override fun logFavoriteAdd(mediaType: String) {
        Timber.d("logFavoriteAdd: mediaType=%s", mediaType.lowercase())
    }

    override fun logFavoriteRemove(
        mediaType: String,
        source: String,
    ) {
        Timber.d("logFavoriteRemove: mediaType=%s, source=%s", mediaType.lowercase(), source.lowercase())
    }
}

internal class DebugAnalyticsComments : Analytics.Comments {
    override fun logCommentAdd(
        mediaType: String,
        content: Analytics.CommentContent,
        hasUserTag: Boolean,
    ) {
        Timber.d("logCommentAdd: mediaType=%s, content=%s, hasUserTag=%s", mediaType.lowercase(), content, hasUserTag)
    }

    override fun logCommentRemove() {
        Timber.d("logCommentRemove")
    }

    override fun logReplyAdd(
        content: Analytics.CommentContent,
        hasUserTag: Boolean,
    ) {
        Timber.d("logReplyAdd: content=%s, hasUserTag=%s", content, hasUserTag)
    }

    override fun logCommentEdit(
        content: Analytics.CommentContent,
        hasUserTag: Boolean,
    ) {
        Timber.d("logCommentEdit: content=%s, hasUserTag=%s", content, hasUserTag)
    }

    override fun logReplyRemove() {
        Timber.d("logReplyRemove")
    }

    override fun logCommentTranslate(characters: Int) {
        Timber.d("logCommentTranslate: characters=%d", characters)
    }

    override fun logFirstReviewCta() {
        Timber.d("logFirstReviewCta")
    }

    override fun logSpoilerReveal() {
        Timber.d("logSpoilerReveal")
    }

    override fun logGifPicker(
        action: String,
        source: String,
    ) {
        Timber.d("logGifPicker: action=%s, source=%s", action, source)
    }
}

internal class DebugAnalyticsProgress : Analytics.Progress {
    override fun logAddWatchedMedia(
        mediaType: String,
        source: String,
        date: String?,
    ) {
        val dateParam = date ?: "now"
        Timber.d(
            "logAddWatchedMedia: mediaType=%s, source=%s, date=%s",
            mediaType.lowercase(),
            source.lowercase(),
            dateParam,
        )
    }

    override fun logAddWatchlistMedia(
        mediaType: String,
        source: String,
    ) {
        Timber.d("logAddWatchlistMedia: mediaType=%s, source=%s", mediaType.lowercase(), source.lowercase())
    }

    override fun logRemoveWatchlistMedia(
        mediaType: String,
        source: String,
    ) {
        Timber.d("logRemoveWatchlistMedia: mediaType=%s, source=%s", mediaType.lowercase(), source.lowercase())
    }

    override fun logRemoveWatchedMedia(
        mediaType: String,
        source: String,
    ) {
        Timber.d("logRemoveWatchedMedia: mediaType=%s, source=%s", mediaType.lowercase(), source.lowercase())
    }

    override fun logCheckInStart(mediaType: String) {
        Timber.d("logCheckInStart: mediaType=%s", mediaType)
    }

    override fun logCheckInStop(mediaType: String) {
        Timber.d("logCheckInStop: mediaType=%s", mediaType)
    }

    override fun logDrop(mediaType: String) {
        Timber.d("logDrop: mediaType=%s", mediaType)
    }

    override fun logHideRecommendation(mediaType: String) {
        Timber.d("logHideRecommendation: mediaType=%s", mediaType)
    }
}

internal class DebugAnalyticsTrivia : Analytics.Trivia {
    override fun logScreenView(source: String) {
        Timber.d("logTriviaScreenView: source=%s", source)
    }
}

internal class DebugAnalyticsPlayback : Analytics.Playback {
    override fun logPlaybackStart(mediaType: String) {
        Timber.d("logPlaybackStart: mediaType=%s", mediaType.lowercase())
    }

    override fun logPlaybackStop(mediaType: String) {
        Timber.d("logPlaybackStop: mediaType=%s", mediaType.lowercase())
    }

    override fun logTrailer(slug: String) {
        Timber.d("logTrailer: slug=%s", slug)
    }

    override fun logExtras(
        slug: String,
        type: String,
    ) {
        Timber.d("logExtras: slug=%s, type=%s", slug, type)
    }

    override fun logSoundtrack(
        source: String,
        position: Int,
        matchedOn: String,
    ) {
        Timber.d("logSoundtrack: source=%s, position=%d, matchedOn=%s", source, position, matchedOn)
    }

    override fun logStreamOn(source: String) {
        Timber.d("logStreamOn: source=%s", source)
    }
}

internal class DebugAnalyticsLists : Analytics.Lists {
    override fun logListItemAdd() {
        Timber.d("logListItemAdd")
    }

    override fun logListItemRemove() {
        Timber.d("logListItemRemove")
    }

    override fun logListCreate() {
        Timber.d("logListCreate")
    }

    override fun logListEdit() {
        Timber.d("logListEdit")
    }

    override fun logListDelete() {
        Timber.d("logListDelete")
    }

    override fun logListLike(liked: Boolean) {
        Timber.d("logListLike: liked=%s", liked)
    }

    override fun logListCollaborator(action: String) {
        Timber.d("logListCollaborator: action=%s", action)
    }

    override fun logSmartListCreate() {
        Timber.d("logSmartListCreate")
    }

    override fun logSmartListUpdate() {
        Timber.d("logSmartListUpdate")
    }

    override fun logSmartListDelete() {
        Timber.d("logSmartListDelete")
    }

    override fun logListSort(
        sortBy: String,
        sortHow: String,
    ) {
        Timber.d("logListSort: sortBy=%s, sortHow=%s", sortBy, sortHow)
    }

    override fun logSharedByOpen() {
        Timber.d("logSharedByOpen")
    }
}

internal class DebugAnalyticsToday : Analytics.Today {
    override fun logOpen(
        source: String,
        hasUnseen: Boolean,
    ) {
        Timber.d("logTodayOpen: source=%s, hasUnseen=%s", source, hasUnseen)
    }

    override fun logStory(type: String) {
        Timber.d("logTodayStory: type=%s", type)
    }

    override fun logClose(
        reason: String,
        durationMs: Long,
        frames: Int,
        groups: Int,
    ) {
        Timber.d("logTodayClose: reason=%s, durationMs=%d, frames=%d, groups=%d", reason, durationMs, frames, groups)
    }

    override fun logAction(
        action: String,
        frame: String,
    ) {
        Timber.d("logTodayAction: action=%s, frame=%s", action, frame)
    }

    override fun logGrouping(grouping: String) {
        Timber.d("logTodayGrouping: grouping=%s", grouping)
    }

    override fun logDay(day: String) {
        Timber.d("logTodayDay: day=%s", day)
    }
}

internal class DebugAnalyticsMixtape : Analytics.Mixtape {
    override fun logOpen(
        source: String,
        type: String,
    ) {
        Timber.d("logMixtapeOpen: source=%s, type=%s", source, type)
    }

    override fun logPick(
        source: String,
        type: String,
        picks: Int,
    ) {
        Timber.d("logMixtapePick: source=%s, type=%s, picks=%d", source, type, picks)
    }

    override fun logNoFits(
        type: String,
        picks: Int,
    ) {
        Timber.d("logMixtapeNoFits: type=%s, picks=%d", type, picks)
    }

    override fun logMix(
        type: String,
        picks: Int,
        fits: Int,
    ) {
        Timber.d("logMixtapeMix: type=%s, picks=%d, fits=%d", type, picks, fits)
    }

    override fun logResult(
        action: String,
        position: Int,
        type: String,
    ) {
        Timber.d("logMixtapeResult: action=%s, position=%d, type=%s", action, position, type)
    }
}

internal class DebugAnalyticsVip : Analytics.Vip {
    override fun logUpsellImpression(source: String) {
        Timber.d("logVipUpsellImpression: source=%s", source)
    }

    override fun logView(
        source: String,
        flow: String,
    ) {
        Timber.d("logVipView: source=%s, flow=%s", source, flow)
    }

    override fun logCheckoutCanceled(
        plan: String,
        source: String,
        flow: String,
    ) {
        Timber.d("logVipCheckoutCanceled: plan=%s, source=%s, flow=%s", plan, source, flow)
    }

    override fun logCheckoutFailed(
        plan: String,
        source: String,
        flow: String,
        error: String,
    ) {
        Timber.d("logVipCheckoutFailed: plan=%s, source=%s, flow=%s, error=%s", plan, source, flow, error)
    }

    override fun logConfirmed(
        plan: String,
        source: String,
        flow: String,
    ) {
        Timber.d("logVipConfirmed: plan=%s, source=%s, flow=%s", plan, source, flow)
    }

    override fun logConfirmFailed(
        plan: String,
        source: String,
        flow: String,
        error: String,
    ) {
        Timber.d("logVipConfirmFailed: plan=%s, source=%s, flow=%s, error=%s", plan, source, flow, error)
    }
}
