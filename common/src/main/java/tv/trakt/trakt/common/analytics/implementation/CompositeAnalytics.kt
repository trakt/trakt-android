package tv.trakt.trakt.common.analytics.implementation

import tv.trakt.trakt.common.analytics.Analytics

internal class CompositeAnalytics(
    private val targets: List<Analytics>,
) : Analytics {
    override val reactions: Analytics.Reactions = CompositeReactions(targets.map(Analytics::reactions))
    override val ratings: Analytics.Ratings = CompositeRatings(targets.map(Analytics::ratings))
    override val comments: Analytics.Comments = CompositeComments(targets.map(Analytics::comments))
    override val progress: Analytics.Progress = CompositeProgress(targets.map(Analytics::progress))
    override val trivia: Analytics.Trivia = CompositeTrivia(targets.map(Analytics::trivia))
    override val playback: Analytics.Playback = CompositePlayback(targets.map(Analytics::playback))
    override val lists: Analytics.Lists = CompositeLists(targets.map(Analytics::lists))
    override val today: Analytics.Today = CompositeToday(targets.map(Analytics::today))
    override val mixtape: Analytics.Mixtape = CompositeMixtape(targets.map(Analytics::mixtape))
    override val vip: Analytics.Vip = CompositeVip(targets.map(Analytics::vip))

    override fun setUserId(userId: String?) {
        targets.forEach { it.setUserId(userId) }
    }

    override fun setUserProperty(
        key: String,
        value: String?,
    ) {
        targets.forEach { it.setUserProperty(key, value) }
    }

    override fun logScreenView(screenName: String) {
        targets.forEach { it.logScreenView(screenName) }
    }

    override fun logUserLogin(source: String) {
        targets.forEach { it.logUserLogin(source) }
    }

    override fun logUserLogout() {
        targets.forEach { it.logUserLogout() }
    }

    override fun logNotificationPermission(granted: Boolean) {
        targets.forEach { it.logNotificationPermission(granted) }
    }

    override fun logMediaModeClick(mode: String) {
        targets.forEach { it.logMediaModeClick(mode) }
    }

    override fun logMediaMode(mode: String) {
        targets.forEach { it.logMediaMode(mode) }
    }

    override fun logShareArrival(
        type: String,
        result: String,
    ) {
        targets.forEach { it.logShareArrival(type, result) }
    }

    override fun logSearch(mode: String) {
        targets.forEach { it.logSearch(mode) }
    }

    override fun logNoteAdd(type: String) {
        targets.forEach { it.logNoteAdd(type) }
    }

    override fun logNoteEdit(type: String) {
        targets.forEach { it.logNoteEdit(type) }
    }

    override fun logNoteDelete(type: String) {
        targets.forEach { it.logNoteDelete(type) }
    }

    override fun logVipGate(feature: String) {
        targets.forEach { it.logVipGate(feature) }
    }

    override fun logVipUpgrade(
        plan: String,
        source: String,
        flow: String,
    ) {
        targets.forEach { it.logVipUpgrade(plan, source, flow) }
    }

    override fun logVipUpsell(source: String) {
        targets.forEach { it.logVipUpsell(source) }
    }

    override fun logShare(
        source: String,
        type: String?,
        method: String?,
        experiment: String?,
    ) {
        targets.forEach { it.logShare(source, type, method, experiment) }
    }

    override fun logShareOpen(
        source: String,
        type: String?,
    ) {
        targets.forEach { it.logShareOpen(source, type) }
    }

    override fun logSharePrompt(
        source: String,
        type: String?,
    ) {
        targets.forEach { it.logSharePrompt(source, type) }
    }

    override fun logFollow(action: String) {
        targets.forEach { it.logFollow(action) }
    }

    override fun logFollowPerson(
        action: String,
        source: String,
    ) {
        targets.forEach { it.logFollowPerson(action, source) }
    }

    override fun logHidePerson(
        action: String,
        source: String,
    ) {
        targets.forEach { it.logHidePerson(action, source) }
    }

    override fun logGettingStartedStart(done: Int) {
        targets.forEach { it.logGettingStartedStart(done) }
    }

    override fun logGettingStartedOpen(
        done: Int,
        total: Int,
    ) {
        targets.forEach { it.logGettingStartedOpen(done, total) }
    }

    override fun logGettingStartedSkip(
        step: String,
        action: String,
    ) {
        targets.forEach { it.logGettingStartedSkip(step, action) }
    }

    override fun logGettingStartedStep(
        step: String,
        source: String,
    ) {
        targets.forEach { it.logGettingStartedStep(step, source) }
    }

    override fun logGettingStartedEnd(
        outcome: String,
        skipped: Int,
    ) {
        targets.forEach { it.logGettingStartedEnd(outcome, skipped) }
    }

    override fun logBlock(blocked: Boolean) {
        targets.forEach { it.logBlock(blocked) }
    }

    override fun logTheme(theme: String) {
        targets.forEach { it.logTheme(theme) }
    }

    override fun logCoverImage(mediaType: String) {
        targets.forEach { it.logCoverImage(mediaType) }
    }

    override fun logSettings(settings: String) {
        targets.forEach { it.logSettings(settings) }
    }

    override fun logCalendarPeriod(action: String) {
        targets.forEach { it.logCalendarPeriod(action) }
    }

    override fun logRecommendedMode(
        source: String,
        mode: String,
    ) {
        targets.forEach { it.logRecommendedMode(source, mode) }
    }

    override fun logFilter(
        id: String,
        set: Boolean,
        mode: String,
    ) {
        targets.forEach { it.logFilter(id, set, mode) }
    }

    override fun logLoginStart(source: String) {
        targets.forEach { it.logLoginStart(source) }
    }

    override fun logLoginFailed(error: String) {
        targets.forEach { it.logLoginFailed(error) }
    }

    override fun logStreamingService(
        action: String,
        service: String,
    ) {
        targets.forEach { it.logStreamingService(action, service) }
    }

    override fun logLightsaber(
        ignited: Boolean,
        mediaType: String,
    ) {
        targets.forEach { it.logLightsaber(ignited, mediaType) }
    }

    override fun logReportOpen(type: String) {
        targets.forEach { it.logReportOpen(type) }
    }

    override fun logOfflineQueued(type: String) {
        targets.forEach { it.logOfflineQueued(type) }
    }

    override fun logOfflineReplayed(
        type: String,
        outcome: String,
    ) {
        targets.forEach { it.logOfflineReplayed(type, outcome) }
    }

    override fun logSpoilerReveal(type: String) {
        targets.forEach { it.logSpoilerReveal(type) }
    }

    override fun logReport(
        type: String,
        reason: String,
        outcome: String,
    ) {
        targets.forEach { it.logReport(type, reason, outcome) }
    }

    override fun logDrilldown(
        source: String,
        type: String?,
    ) {
        targets.forEach { it.logDrilldown(source, type) }
    }

    override fun logSummaryDrilldown(
        source: String,
        type: String,
    ) {
        targets.forEach { it.logSummaryDrilldown(source, type) }
    }

    override fun logLink(
        source: String,
        target: String,
    ) {
        targets.forEach { it.logLink(source, target) }
    }

    override fun logBannerDismiss(
        id: String,
        value: String,
    ) {
        targets.forEach { it.logBannerDismiss(id, value) }
    }

    override fun logInsightsOpen(
        source: String,
        tab: String,
    ) {
        targets.forEach { it.logInsightsOpen(source, tab) }
    }

    override fun logInsightsTab(tab: String) {
        targets.forEach { it.logInsightsTab(tab) }
    }

    override fun logLoreOpen(mediaType: String) {
        targets.forEach { it.logLoreOpen(mediaType) }
    }

    override fun logLoreTab(
        mediaType: String,
        tab: String,
    ) {
        targets.forEach { it.logLoreTab(mediaType, tab) }
    }

    override fun logRecapOpen() {
        targets.forEach { it.logRecapOpen() }
    }

    override fun logRecapTab(tab: String) {
        targets.forEach { it.logRecapTab(tab) }
    }

    override fun logEpisodeTab(tab: String) {
        targets.forEach { it.logEpisodeTab(tab) }
    }

    override fun logEpisodeSwitch() {
        targets.forEach { it.logEpisodeSwitch() }
    }

    override fun logRecapChapter() {
        targets.forEach { it.logRecapChapter() }
    }

    override fun logPersonEpisodes() {
        targets.forEach { it.logPersonEpisodes() }
    }

    override fun logAwardsOpen(
        source: String,
        type: String,
    ) {
        targets.forEach { it.logAwardsOpen(source, type) }
    }

    override fun logRelatedMode(
        source: String,
        mode: String,
    ) {
        targets.forEach { it.logRelatedMode(source, mode) }
    }

    override fun logLoreReveal(mediaType: String) {
        targets.forEach { it.logLoreReveal(mediaType) }
    }

    override fun logSeasonalFilter(
        id: String,
        enabled: Boolean,
    ) {
        targets.forEach { it.logSeasonalFilter(id, enabled) }
    }
}

private class CompositeReactions(
    private val targets: List<Analytics.Reactions>,
) : Analytics.Reactions {
    override fun logReactionAdd(
        reaction: String,
        source: String,
    ) {
        targets.forEach { it.logReactionAdd(reaction, source) }
    }

    override fun logReactionRemove(source: String) {
        targets.forEach { it.logReactionRemove(source) }
    }

    override fun logMediaReactionAdd(
        reaction: String,
        mediaType: String,
        source: String?,
    ) {
        targets.forEach { it.logMediaReactionAdd(reaction, mediaType, source) }
    }

    override fun logMediaReactionRemove(
        reaction: String,
        mediaType: String,
        source: String?,
    ) {
        targets.forEach { it.logMediaReactionRemove(reaction, mediaType, source) }
    }
}

private class CompositeRatings(
    private val targets: List<Analytics.Ratings>,
) : Analytics.Ratings {
    override fun logRatingAdd(
        rating: Int,
        mediaType: String,
        source: String?,
    ) {
        targets.forEach { it.logRatingAdd(rating, mediaType, source) }
    }

    override fun logRatingChange(
        rating: Int,
        mediaType: String,
        source: String?,
    ) {
        targets.forEach { it.logRatingChange(rating, mediaType, source) }
    }

    override fun logRatingRemove(
        mediaType: String,
        source: String?,
    ) {
        targets.forEach { it.logRatingRemove(mediaType, source) }
    }

    override fun logFavoriteAdd(mediaType: String) {
        targets.forEach { it.logFavoriteAdd(mediaType) }
    }

    override fun logFavoriteRemove(
        mediaType: String,
        source: String,
    ) {
        targets.forEach { it.logFavoriteRemove(mediaType, source) }
    }
}

private class CompositeComments(
    private val targets: List<Analytics.Comments>,
) : Analytics.Comments {
    override fun logCommentAdd(
        mediaType: String,
        content: Analytics.CommentContent,
        hasUserTag: Boolean,
    ) {
        targets.forEach { it.logCommentAdd(mediaType, content, hasUserTag) }
    }

    override fun logCommentRemove() {
        targets.forEach { it.logCommentRemove() }
    }

    override fun logReplyAdd(
        content: Analytics.CommentContent,
        hasUserTag: Boolean,
    ) {
        targets.forEach { it.logReplyAdd(content, hasUserTag) }
    }

    override fun logCommentEdit(
        content: Analytics.CommentContent,
        hasUserTag: Boolean,
    ) {
        targets.forEach { it.logCommentEdit(content, hasUserTag) }
    }

    override fun logReplyRemove() {
        targets.forEach { it.logReplyRemove() }
    }

    override fun logCommentTranslate(characters: Int) {
        targets.forEach { it.logCommentTranslate(characters) }
    }

    override fun logFirstReviewCta() {
        targets.forEach { it.logFirstReviewCta() }
    }

    override fun logSpoilerReveal() {
        targets.forEach { it.logSpoilerReveal() }
    }

    override fun logGifPicker(
        action: String,
        source: String,
    ) {
        targets.forEach { it.logGifPicker(action, source) }
    }
}

private class CompositeProgress(
    private val targets: List<Analytics.Progress>,
) : Analytics.Progress {
    override fun logAddWatchedMedia(
        mediaType: String,
        source: String,
        date: String?,
    ) {
        targets.forEach { it.logAddWatchedMedia(mediaType, source, date) }
    }

    override fun logRemoveWatchedMedia(
        mediaType: String,
        source: String,
    ) {
        targets.forEach { it.logRemoveWatchedMedia(mediaType, source) }
    }

    override fun logAddWatchlistMedia(
        mediaType: String,
        source: String,
    ) {
        targets.forEach { it.logAddWatchlistMedia(mediaType, source) }
    }

    override fun logRemoveWatchlistMedia(
        mediaType: String,
        source: String,
    ) {
        targets.forEach { it.logRemoveWatchlistMedia(mediaType, source) }
    }

    override fun logCheckInStart(mediaType: String) {
        targets.forEach { it.logCheckInStart(mediaType) }
    }

    override fun logCheckInStop(mediaType: String) {
        targets.forEach { it.logCheckInStop(mediaType) }
    }

    override fun logDrop(mediaType: String) {
        targets.forEach { it.logDrop(mediaType) }
    }

    override fun logHideRecommendation(mediaType: String) {
        targets.forEach { it.logHideRecommendation(mediaType) }
    }
}

private class CompositeTrivia(
    private val targets: List<Analytics.Trivia>,
) : Analytics.Trivia {
    override fun logScreenView(source: String) {
        targets.forEach { it.logScreenView(source) }
    }
}

private class CompositePlayback(
    private val targets: List<Analytics.Playback>,
) : Analytics.Playback {
    override fun logPlaybackStart(mediaType: String) {
        targets.forEach { it.logPlaybackStart(mediaType) }
    }

    override fun logPlaybackStop(mediaType: String) {
        targets.forEach { it.logPlaybackStop(mediaType) }
    }

    override fun logTrailer(slug: String) {
        targets.forEach { it.logTrailer(slug) }
    }

    override fun logExtras(
        slug: String,
        type: String,
    ) {
        targets.forEach { it.logExtras(slug, type) }
    }

    override fun logSoundtrack(
        source: String,
        position: Int,
        matchedOn: String,
    ) {
        targets.forEach { it.logSoundtrack(source, position, matchedOn) }
    }

    override fun logStreamOn(source: String) {
        targets.forEach { it.logStreamOn(source) }
    }
}

private class CompositeLists(
    private val targets: List<Analytics.Lists>,
) : Analytics.Lists {
    override fun logListItemAdd() {
        targets.forEach { it.logListItemAdd() }
    }

    override fun logListItemRemove() {
        targets.forEach { it.logListItemRemove() }
    }

    override fun logListCreate() {
        targets.forEach { it.logListCreate() }
    }

    override fun logListEdit() {
        targets.forEach { it.logListEdit() }
    }

    override fun logListDelete() {
        targets.forEach { it.logListDelete() }
    }

    override fun logListLike(liked: Boolean) {
        targets.forEach { it.logListLike(liked) }
    }

    override fun logListCollaborator(action: String) {
        targets.forEach { it.logListCollaborator(action) }
    }

    override fun logSmartListCreate() {
        targets.forEach { it.logSmartListCreate() }
    }

    override fun logSmartListUpdate() {
        targets.forEach { it.logSmartListUpdate() }
    }

    override fun logSmartListDelete() {
        targets.forEach { it.logSmartListDelete() }
    }

    override fun logListSort(
        sortBy: String,
        sortHow: String,
    ) {
        targets.forEach { it.logListSort(sortBy, sortHow) }
    }

    override fun logSharedByOpen() {
        targets.forEach { it.logSharedByOpen() }
    }
}

private class CompositeToday(
    private val targets: List<Analytics.Today>,
) : Analytics.Today {
    override fun logOpen(
        source: String,
        hasUnseen: Boolean,
    ) {
        targets.forEach { it.logOpen(source, hasUnseen) }
    }

    override fun logStory(type: String) {
        targets.forEach { it.logStory(type) }
    }

    override fun logClose(
        reason: String,
        durationMs: Long,
        frames: Int,
        groups: Int,
    ) {
        targets.forEach {
            it.logClose(
                reason = reason,
                durationMs = durationMs,
                frames = frames,
                groups = groups,
            )
        }
    }

    override fun logAction(
        action: String,
        frame: String,
    ) {
        targets.forEach { it.logAction(action, frame) }
    }

    override fun logGrouping(grouping: String) {
        targets.forEach { it.logGrouping(grouping) }
    }

    override fun logDay(day: String) {
        targets.forEach { it.logDay(day) }
    }
}

private class CompositeMixtape(
    private val targets: List<Analytics.Mixtape>,
) : Analytics.Mixtape {
    override fun logOpen(
        source: String,
        type: String,
    ) {
        targets.forEach { it.logOpen(source, type) }
    }

    override fun logPick(
        source: String,
        type: String,
        picks: Int,
    ) {
        targets.forEach { it.logPick(source = source, type = type, picks = picks) }
    }

    override fun logNoFits(
        type: String,
        picks: Int,
    ) {
        targets.forEach { it.logNoFits(type, picks) }
    }

    override fun logMix(
        type: String,
        picks: Int,
        fits: Int,
    ) {
        targets.forEach { it.logMix(type = type, picks = picks, fits = fits) }
    }

    override fun logResult(
        action: String,
        position: Int,
        type: String,
    ) {
        targets.forEach { it.logResult(action = action, position = position, type = type) }
    }
}

private class CompositeVip(
    private val targets: List<Analytics.Vip>,
) : Analytics.Vip {
    override fun logUpsellImpression(source: String) {
        targets.forEach { it.logUpsellImpression(source) }
    }

    override fun logView(
        source: String,
        flow: String,
    ) {
        targets.forEach { it.logView(source, flow) }
    }

    override fun logCheckoutCanceled(
        plan: String,
        source: String,
        flow: String,
    ) {
        targets.forEach { it.logCheckoutCanceled(plan, source, flow) }
    }

    override fun logCheckoutFailed(
        plan: String,
        source: String,
        flow: String,
        error: String,
    ) {
        targets.forEach { it.logCheckoutFailed(plan, source, flow, error) }
    }

    override fun logConfirmed(
        plan: String,
        source: String,
        flow: String,
    ) {
        targets.forEach { it.logConfirmed(plan, source, flow) }
    }

    override fun logConfirmFailed(
        plan: String,
        source: String,
        flow: String,
        error: String,
    ) {
        targets.forEach { it.logConfirmFailed(plan, source, flow, error) }
    }
}
