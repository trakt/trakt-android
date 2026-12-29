package tv.trakt.trakt.common.analytics.implementation.hal

import tv.trakt.trakt.common.analytics.Analytics
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.DIM_ACTION
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.DIM_ERROR
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.DIM_EXPERIMENT
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.DIM_FEATURE
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.DIM_FLOW
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.DIM_ID
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.DIM_METHOD
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.DIM_MODE
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.DIM_OUTCOME
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.DIM_PLAN
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.DIM_REASON
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.DIM_ROUTE
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.DIM_SERVICE
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.DIM_SET
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.DIM_SETTINGS
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.DIM_SOURCE
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.DIM_STATE
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.DIM_STEP
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.DIM_TAB
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.DIM_TARGET
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.DIM_THEME
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.DIM_TYPE
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.DIM_VALUE
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.EVENT_ADD_NOTE
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.EVENT_AWARDS
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.EVENT_BANNER_DISMISS
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.EVENT_BLOCK
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.EVENT_CALENDAR_PERIOD
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.EVENT_COVER_IMAGE
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.EVENT_DELETE_NOTE
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.EVENT_DISCOVER_MODE
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.EVENT_DRILLDOWN
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.EVENT_EDIT_NOTE
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.EVENT_EPISODE_SWITCH
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.EVENT_EPISODE_TAB
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.EVENT_FILTER
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.EVENT_FOLLOW
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.EVENT_FOLLOW_PERSON
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.EVENT_GETTING_STARTED_END
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.EVENT_GETTING_STARTED_OPEN
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.EVENT_GETTING_STARTED_SKIP
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.EVENT_GETTING_STARTED_START
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.EVENT_GETTING_STARTED_STEP
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.EVENT_HIDE_PERSON
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.EVENT_INSIGHTS_OPEN
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.EVENT_INSIGHTS_TAB
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.EVENT_LINK
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.EVENT_LOGIN_COMPLETE
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.EVENT_LOGIN_FAILED
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.EVENT_LOGIN_START
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.EVENT_LOGOUT
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.EVENT_MOVIE_LORE_OPEN
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.EVENT_MOVIE_LORE_REVEAL
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.EVENT_MOVIE_LORE_TAB
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.EVENT_OFFLINE_QUEUED
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.EVENT_OFFLINE_REPLAYED
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.EVENT_PAGE_VIEW
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.EVENT_PERSON_EPISODES
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.EVENT_RECAP_CHAPTER
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.EVENT_RECAP_OPEN
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.EVENT_RECAP_TAB
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.EVENT_RECOMMENDED_MODE
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.EVENT_RELATED_MODE
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.EVENT_REPORT
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.EVENT_REPORT_OPEN
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.EVENT_SEARCH
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.EVENT_SEASONAL_FILTER
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.EVENT_SETTINGS
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.EVENT_SHARE
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.EVENT_SHARE_ARRIVAL
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.EVENT_SHARE_OPEN
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.EVENT_SHARE_PROMPT
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.EVENT_SHOW_LORE_OPEN
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.EVENT_SHOW_LORE_REVEAL
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.EVENT_SHOW_LORE_TAB
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.EVENT_SPOILER_REVEAL
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.EVENT_STREAMING_SERVICE
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.EVENT_SUMMARY_DRILLDOWN
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.EVENT_THEME
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.EVENT_VIP_GATE
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.EVENT_VIP_UPGRADE
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.EVENT_VIP_UPSELL
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.METRIC_DONE
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.METRIC_SKIPPED
import tv.trakt.trakt.common.analytics.implementation.hal.HalContract.METRIC_TOTAL

private const val MEDIA_MODE_TOGGLE_SOURCE = "media-mode-toggle"
private const val USER_PROPERTY_VIP = "vip"
private const val GETTING_STARTED_SET = "first-steps"

internal class HalAnalytics(
    private val events: HalEvents,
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
    override fun setUserId(userId: String?) = Unit

    override fun setUserProperty(
        key: String,
        value: String?,
    ) {
        if (key != USER_PROPERTY_VIP) return
        events.setUserType(halUserType(value))
    }

    override fun logScreenView(screenName: String) {
        events.track(EVENT_PAGE_VIEW, dims = mapOf(DIM_ROUTE to halRoute(screenName)))
    }

    override fun logUserLogin(source: String) {
        events.track(EVENT_LOGIN_COMPLETE)
    }

    override fun logUserLogout() {
        events.track(EVENT_LOGOUT)
    }

    override fun logNotificationPermission(granted: Boolean) = Unit

    override fun logMediaModeClick(mode: String) {
        val mediaMode = halMediaMode(mode) ?: return
        events.track(
            EVENT_DISCOVER_MODE,
            dims = mapOf(
                DIM_SOURCE to MEDIA_MODE_TOGGLE_SOURCE,
                DIM_MODE to mediaMode,
            ),
        )
    }

    override fun logMediaMode(mode: String) = Unit

    override fun logShareArrival(
        type: String,
        result: String,
    ) {
        events.track(
            EVENT_SHARE_ARRIVAL,
            dims = mapOf(
                DIM_TYPE to type.lowercase(),
                DIM_OUTCOME to result.lowercase(),
            ),
        )
    }

    override fun logSearch(mode: String) {
        val searchMode = halSearchMode(mode) ?: return
        events.track(EVENT_SEARCH, dims = mapOf(DIM_MODE to searchMode))
    }

    override fun logNoteAdd(type: String) {
        events.track(EVENT_ADD_NOTE, dims = mapOf(DIM_TYPE to type.lowercase()))
    }

    override fun logNoteEdit(type: String) {
        events.track(EVENT_EDIT_NOTE, dims = mapOf(DIM_TYPE to type.lowercase()))
    }

    override fun logNoteDelete(type: String) {
        events.track(EVENT_DELETE_NOTE, dims = mapOf(DIM_TYPE to type.lowercase()))
    }

    override fun logVipGate(feature: String) {
        events.track(EVENT_VIP_GATE, dims = mapOf(DIM_FEATURE to feature.lowercase()))
    }

    override fun logVipUpgrade(
        plan: String,
        source: String,
        flow: String,
    ) {
        events.track(
            EVENT_VIP_UPGRADE,
            dims = mapOf(DIM_PLAN to plan.lowercase(), DIM_SOURCE to source, DIM_FLOW to flow),
        )
    }

    override fun logVipUpsell(source: String) {
        events.track(EVENT_VIP_UPSELL, dims = mapOf(DIM_SOURCE to source))
    }

    override fun logShare(
        source: String,
        type: String?,
        method: String?,
        experiment: String?,
    ) {
        val dims = shareDims(source, type) + listOfNotNull(
            method?.let { DIM_METHOD to it },
            experiment?.let { DIM_EXPERIMENT to it },
        )
        events.track(EVENT_SHARE, dims = dims)
    }

    override fun logShareOpen(
        source: String,
        type: String?,
    ) {
        events.track(EVENT_SHARE_OPEN, dims = shareDims(source, type))
    }

    override fun logSharePrompt(
        source: String,
        type: String?,
    ) {
        events.track(EVENT_SHARE_PROMPT, dims = shareDims(source, type))
    }

    private fun shareDims(
        source: String,
        type: String?,
    ) = buildMap {
        put(DIM_SOURCE, source)
        type?.let { put(DIM_TYPE, it.lowercase()) }
    }

    override fun logFollow(action: String) {
        events.track(EVENT_FOLLOW, dims = mapOf(DIM_ACTION to action))
    }

    override fun logFollowPerson(
        action: String,
        source: String,
    ) {
        events.track(EVENT_FOLLOW_PERSON, dims = mapOf(DIM_ACTION to action, DIM_SOURCE to source))
    }

    override fun logHidePerson(
        action: String,
        source: String,
    ) {
        events.track(EVENT_HIDE_PERSON, dims = mapOf(DIM_ACTION to action, DIM_SOURCE to source))
    }

    override fun logGettingStartedStart(done: Int) {
        events.track(
            EVENT_GETTING_STARTED_START,
            dims = mapOf(DIM_SET to GETTING_STARTED_SET),
            metrics = mapOf(METRIC_DONE to done.toLong()),
        )
    }

    override fun logGettingStartedOpen(
        done: Int,
        total: Int,
    ) {
        events.track(
            EVENT_GETTING_STARTED_OPEN,
            dims = mapOf(DIM_SET to GETTING_STARTED_SET),
            metrics = mapOf(METRIC_DONE to done.toLong(), METRIC_TOTAL to total.toLong()),
        )
    }

    override fun logGettingStartedSkip(
        step: String,
        action: String,
    ) {
        events.track(
            EVENT_GETTING_STARTED_SKIP,
            dims = mapOf(DIM_SET to GETTING_STARTED_SET, DIM_STEP to step, DIM_ACTION to action),
        )
    }

    override fun logGettingStartedStep(
        step: String,
        source: String,
    ) {
        events.track(
            EVENT_GETTING_STARTED_STEP,
            dims = mapOf(DIM_SET to GETTING_STARTED_SET, DIM_STEP to step, DIM_SOURCE to source),
        )
    }

    override fun logGettingStartedEnd(
        outcome: String,
        skipped: Int,
    ) {
        events.track(
            EVENT_GETTING_STARTED_END,
            dims = mapOf(DIM_SET to GETTING_STARTED_SET, DIM_OUTCOME to outcome),
            metrics = mapOf(METRIC_SKIPPED to skipped.toLong()),
        )
    }

    override fun logBlock(blocked: Boolean) {
        events.track(EVENT_BLOCK, dims = mapOf(DIM_ACTION to if (blocked) "block" else "unblock"))
    }

    override fun logTheme(theme: String) {
        events.track(EVENT_THEME, dims = mapOf(DIM_THEME to theme.lowercase()))
    }

    override fun logCoverImage(mediaType: String) {
        events.track(EVENT_COVER_IMAGE, dims = mapOf(DIM_TYPE to mediaType.lowercase()))
    }

    override fun logSettings(settings: String) {
        events.track(EVENT_SETTINGS, dims = mapOf(DIM_SETTINGS to settings.lowercase()))
    }

    override fun logCalendarPeriod(action: String) {
        events.track(EVENT_CALENDAR_PERIOD, dims = mapOf(DIM_ACTION to action))
    }

    override fun logRecommendedMode(
        source: String,
        mode: String,
    ) {
        events.track(
            EVENT_RECOMMENDED_MODE,
            dims = mapOf(DIM_SOURCE to halRoute(source), DIM_MODE to mode),
        )
    }

    override fun logFilter(
        id: String,
        set: Boolean,
        mode: String,
    ) {
        events.track(
            EVENT_FILTER,
            dims = mapOf(
                DIM_ID to id,
                DIM_ACTION to if (set) "set" else "reset",
                DIM_MODE to mode.lowercase(),
            ),
        )
    }

    override fun logLoginStart(source: String) {
        events.track(EVENT_LOGIN_START, dims = mapOf(DIM_SOURCE to source), allowAnonymous = true)
    }

    override fun logLoginFailed(error: String) {
        events.track(EVENT_LOGIN_FAILED, dims = mapOf(DIM_ERROR to error), allowAnonymous = true)
    }

    override fun logStreamingService(
        action: String,
        service: String,
    ) {
        events.track(
            EVENT_STREAMING_SERVICE,
            dims = mapOf(DIM_ACTION to action, DIM_SERVICE to service),
        )
    }

    override fun logLightsaber(
        ignited: Boolean,
        mediaType: String,
    ) = Unit

    override fun logReportOpen(type: String) {
        events.track(EVENT_REPORT_OPEN, dims = mapOf(DIM_TYPE to type))
    }

    override fun logOfflineQueued(type: String) {
        events.track(EVENT_OFFLINE_QUEUED, dims = mapOf(DIM_TYPE to type))
    }

    override fun logOfflineReplayed(
        type: String,
        outcome: String,
    ) {
        events.track(
            EVENT_OFFLINE_REPLAYED,
            dims = mapOf(
                DIM_TYPE to type,
                DIM_OUTCOME to outcome,
            ),
        )
    }

    override fun logSpoilerReveal(type: String) {
        events.track(EVENT_SPOILER_REVEAL, dims = mapOf(DIM_TYPE to type))
    }

    override fun logReport(
        type: String,
        reason: String,
        outcome: String,
    ) {
        events.track(
            EVENT_REPORT,
            dims = mapOf(DIM_TYPE to type, DIM_REASON to reason, DIM_OUTCOME to outcome),
        )
    }

    override fun logDrilldown(
        source: String,
        type: String?,
    ) {
        val dims = buildMap {
            put(DIM_SOURCE, source)
            type?.let { put(DIM_TYPE, it) }
        }
        events.track(EVENT_DRILLDOWN, dims = dims)
    }

    override fun logSummaryDrilldown(
        source: String,
        type: String,
    ) {
        events.track(
            EVENT_SUMMARY_DRILLDOWN,
            dims = mapOf(DIM_SOURCE to source, DIM_TYPE to type),
        )
    }

    override fun logLink(
        source: String,
        target: String,
    ) {
        events.track(EVENT_LINK, dims = mapOf(DIM_SOURCE to source, DIM_TARGET to target))
    }

    override fun logBannerDismiss(
        id: String,
        value: String,
    ) {
        events.track(EVENT_BANNER_DISMISS, dims = mapOf(DIM_ID to id, DIM_VALUE to value))
    }

    override fun logInsightsOpen(
        source: String,
        tab: String,
    ) {
        events.track(EVENT_INSIGHTS_OPEN, dims = mapOf(DIM_SOURCE to source, DIM_TAB to tab))
    }

    override fun logInsightsTab(tab: String) {
        events.track(EVENT_INSIGHTS_TAB, dims = mapOf(DIM_TAB to tab))
    }

    override fun logLoreOpen(mediaType: String) {
        events.track(if (mediaType.isShow()) EVENT_SHOW_LORE_OPEN else EVENT_MOVIE_LORE_OPEN)
    }

    override fun logLoreTab(
        mediaType: String,
        tab: String,
    ) {
        events.track(
            if (mediaType.isShow()) EVENT_SHOW_LORE_TAB else EVENT_MOVIE_LORE_TAB,
            dims = mapOf(DIM_TAB to tab),
        )
    }

    override fun logLoreReveal(mediaType: String) {
        events.track(if (mediaType.isShow()) EVENT_SHOW_LORE_REVEAL else EVENT_MOVIE_LORE_REVEAL)
    }

    override fun logRecapOpen() {
        events.track(EVENT_RECAP_OPEN)
    }

    override fun logRecapTab(tab: String) {
        events.track(EVENT_RECAP_TAB, dims = mapOf(DIM_TAB to tab))
    }

    override fun logEpisodeTab(tab: String) {
        events.track(EVENT_EPISODE_TAB, dims = mapOf(DIM_TAB to tab))
    }

    override fun logEpisodeSwitch() {
        events.track(EVENT_EPISODE_SWITCH)
    }

    override fun logRecapChapter() {
        events.track(EVENT_RECAP_CHAPTER)
    }

    override fun logPersonEpisodes() {
        events.track(EVENT_PERSON_EPISODES)
    }

    override fun logAwardsOpen(
        source: String,
        type: String,
    ) {
        events.track(EVENT_AWARDS, dims = mapOf(DIM_SOURCE to source, DIM_TYPE to type))
    }

    override fun logRelatedMode(
        source: String,
        mode: String,
    ) {
        events.track(
            EVENT_RELATED_MODE,
            dims = mapOf(DIM_SOURCE to halRoute(source), DIM_MODE to mode),
        )
    }

    private fun String.isShow(): Boolean = halMediaMode(this) == "show"

    override fun logSeasonalFilter(
        id: String,
        enabled: Boolean,
    ) {
        events.track(
            EVENT_SEASONAL_FILTER,
            dims = mapOf(
                DIM_ID to id,
                DIM_STATE to if (enabled) "enabled" else "disabled",
            ),
        )
    }
}
