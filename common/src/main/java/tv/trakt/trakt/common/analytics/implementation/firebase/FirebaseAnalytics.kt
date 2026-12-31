package tv.trakt.trakt.common.analytics.implementation.firebase

import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.analytics.FirebaseAnalytics.Event.LOGIN
import com.google.firebase.analytics.FirebaseAnalytics.Event.SCREEN_VIEW
import com.google.firebase.analytics.FirebaseAnalytics.Param
import com.google.firebase.analytics.ParametersBuilder
import com.google.firebase.analytics.logEvent
import com.google.firebase.crashlytics.FirebaseCrashlytics
import tv.trakt.trakt.common.analytics.Analytics

// Android V3 events identifier
private const val EVENT_NAME_PREFIX = "av3_"

private const val EVENT_NAME_LIMIT = 40
private const val EVENT_NAME_ERROR = "Firebase event names must be less than 40 characters long"

private const val PARAMETER_MEDIA_TYPE = "media_type"
private const val PARAMETER_METHOD = "method"
private const val PARAMETER_EXPERIMENT = "experiment"
private const val PARAMETER_SOURCE = "source"
private const val PARAMETER_DATE = "date"
private const val PARAMETER_REACTION = "reaction"
private const val PARAMETER_RATING = "rating_value"
private const val PARAMETER_COUNT = "count"
private const val PARAMETER_RESULT = "result"
private const val PARAMETER_MODE = "mode"
private const val PARAMETER_FEATURE = "feature"
private const val PARAMETER_PLAN = "plan"
private const val PARAMETER_FLOW = "flow"
private const val PARAMETER_ERROR = "error"
private const val PARAMETER_CONTENT = "content_type"
private const val PARAMETER_TYPE = "type"
private const val PARAMETER_ACTION = "action"
private const val PARAMETER_STATE = "state"
private const val PARAMETER_REASON = "reason"
private const val PARAMETER_DURATION = "duration_ms"
private const val PARAMETER_FRAMES = "frames"
private const val PARAMETER_GROUPS = "groups"
private const val PARAMETER_FRAME = "frame"
private const val PARAMETER_GROUPING = "grouping"
private const val PARAMETER_DAY = "day"
private const val PARAMETER_THEME = "theme"
private const val PARAMETER_SETTINGS = "settings"
private const val PARAMETER_ID = "id"
private const val PARAMETER_SLUG = "slug"
private const val PARAMETER_SORT_BY = "sort_by"
private const val PARAMETER_SORT_HOW = "sort_how"
private const val PARAMETER_SERVICE = "service"
private const val PARAMETER_OUTCOME = "outcome"
private const val PARAMETER_TARGET = "target"
private const val PARAMETER_VALUE = "value"
private const val PARAMETER_TAB = "tab"
private const val PARAMETER_POSITION = "position"
private const val PARAMETER_MATCHED_ON = "matched_on"
private const val PARAMETER_PICKS = "picks"
private const val PARAMETER_FITS = "fits"
private const val PARAMETER_DONE = "done"
private const val PARAMETER_TOTAL = "total"
private const val PARAMETER_STEP = "step"
private const val PARAMETER_SKIPPED = "skipped"

private fun eventName(name: String) = "$EVENT_NAME_PREFIX$name"

private fun requireEventNames(vararg names: String) {
    names.forEach { require(eventName(it).length <= EVENT_NAME_LIMIT) { EVENT_NAME_ERROR } }
}

private fun Analytics.CommentContent.parameterValue(): String {
    return when (this) {
        Analytics.CommentContent.Text -> "text"
        Analytics.CommentContent.Gif -> "gif"
        Analytics.CommentContent.TextAndGif -> "text_and_gif"
    }
}

internal class FirebaseAnalytics(
    private val firebaseAnalytics: FirebaseAnalytics,
    private val firebaseCrashlytics: FirebaseCrashlytics,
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
    companion object Event {
        const val LOGOUT = "logout"
        const val NOTIFICATION_PERMISSION_ACCEPTED = "notification_permission_accepted"
        const val NOTIFICATION_PERMISSION_DENIED = "notification_permission_denied"
        const val MEDIA_MODE = "media_mode"
        const val MEDIA_MODE_CLICK = "media_mode_click"
        const val SHARE_ARRIVAL = "share_arrival"
        const val SEARCH = "search"
        const val VIP_UPGRADE = "vip_upgrade"
        const val VIP_UPSELL = "vip_upsell"
        const val VIP_GATE = "vip_gate"
        const val NOTE_ADD = "note_add"
        const val NOTE_EDIT = "note_edit"
        const val NOTE_DELETE = "note_delete"
        const val SHARE = "share"
        const val SHARE_OPEN = "share_open"
        const val SHARE_PROMPT = "share_prompt"
        const val SOCIAL_FOLLOW = "social_follow"
        const val PERSON_FOLLOW = "person_follow"
        const val PERSON_HIDE = "person_hide"
        const val SOCIAL_BLOCK = "social_block"
        const val GETTING_STARTED_START = "getting_started_start"
        const val GETTING_STARTED_OPEN = "getting_started_open"
        const val GETTING_STARTED_SKIP = "getting_started_skip"
        const val GETTING_STARTED_STEP = "getting_started_step"
        const val GETTING_STARTED_END = "getting_started_end"
        const val SETTINGS_THEME = "settings_theme"
        const val SETTINGS_COVER_IMAGE = "settings_cover_image"
        const val SETTINGS_CHANGE = "settings_change"
        const val CALENDAR_PERIOD = "calendar_period"
        const val RECOMMENDED_MODE = "recommended_mode"
        const val FILTER_CHANGE = "filter_change"
        const val LOGIN_START = "login_start"
        const val LOGIN_FAIL = "login_fail"
        const val STREAMING_SERVICE = "streaming_service"
        const val REPORT_OPEN = "report_open"
        const val OFFLINE_QUEUED = "offline_queued"
        const val OFFLINE_REPLAYED = "offline_replayed"
        const val SPOILER_REVEAL = "spoiler_reveal"
        const val REPORT_SEND = "report_send"
        const val STATS_DRILLDOWN = "stats_drilldown"
        const val SUMMARY_DRILLDOWN = "summary_drilldown"
        const val LINK_OPEN = "link_open"
        const val BANNER_DISMISS = "banner_dismiss"
        const val EASTER_EGG_LIGHTSABER = "easter_egg_lightsaber"
        const val SEASONAL_FILTER = "seasonal_filter"
        const val INSIGHTS_OPEN = "insights_open"
        const val INSIGHTS_TAB = "insights_tab"
        const val LORE_OPEN = "lore_open"
        const val LORE_TAB = "lore_tab"
        const val LORE_REVEAL = "lore_reveal"
        const val RECAP_OPEN = "recap_open"
        const val RECAP_TAB = "recap_tab"
        const val EPISODE_TAB = "episode_tab"
        const val EPISODE_SWITCH = "episode_switch"
        const val RECAP_CHAPTER = "recap_chapter"
        const val AWARDS_OPEN = "awards_open"
        const val PERSON_EPISODES = "person_episodes"
        const val RELATED_MODE = "related_mode"
    }

    init {
        require(eventName(LOGOUT).length <= EVENT_NAME_LIMIT) { EVENT_NAME_ERROR }
        require(eventName(SHARE_ARRIVAL).length <= EVENT_NAME_LIMIT) { EVENT_NAME_ERROR }
        requireEventNames(
            NOTIFICATION_PERMISSION_ACCEPTED,
            NOTIFICATION_PERMISSION_DENIED,
            SEARCH,
            VIP_UPGRADE,
            VIP_UPSELL,
            VIP_GATE,
            NOTE_ADD,
            NOTE_EDIT,
            NOTE_DELETE,
            SHARE,
            SHARE_OPEN,
            SHARE_PROMPT,
            SOCIAL_FOLLOW,
            PERSON_FOLLOW,
            PERSON_HIDE,
            SOCIAL_BLOCK,
            GETTING_STARTED_START,
            GETTING_STARTED_OPEN,
            GETTING_STARTED_SKIP,
            GETTING_STARTED_STEP,
            GETTING_STARTED_END,
            SETTINGS_THEME,
            SETTINGS_COVER_IMAGE,
            SETTINGS_CHANGE,
            CALENDAR_PERIOD,
            RECOMMENDED_MODE,
            FILTER_CHANGE,
            LOGIN_START,
            LOGIN_FAIL,
            STREAMING_SERVICE,
            REPORT_OPEN,
            OFFLINE_QUEUED,
            OFFLINE_REPLAYED,
            SPOILER_REVEAL,
            REPORT_SEND,
            STATS_DRILLDOWN,
            SUMMARY_DRILLDOWN,
            LINK_OPEN,
            BANNER_DISMISS,
            EASTER_EGG_LIGHTSABER,
            SEASONAL_FILTER,
            INSIGHTS_OPEN,
            INSIGHTS_TAB,
            LORE_OPEN,
            LORE_TAB,
            LORE_REVEAL,
            RECAP_OPEN,
            RECAP_TAB,
            RECAP_CHAPTER,
            EPISODE_TAB,
            EPISODE_SWITCH,
            AWARDS_OPEN,
            PERSON_EPISODES,
            RELATED_MODE,
        )
    }

    override fun setUserId(userId: String?) {
        firebaseAnalytics.setUserId(userId)
        userId?.let { firebaseCrashlytics.setUserId(it) }
    }

    override fun setUserProperty(
        key: String,
        value: String?,
    ) {
        firebaseAnalytics.setUserProperty(key, value)
    }

    override fun logScreenView(screenName: String) {
        firebaseAnalytics.logEvent(eventName(SCREEN_VIEW)) {
            param(Param.SCREEN_NAME, screenName)
        }
    }

    override fun logUserLogin(source: String) {
        firebaseAnalytics.logEvent(eventName(LOGIN)) {
            param(PARAMETER_SOURCE, source.lowercase())
        }
    }

    override fun logUserLogout() {
        firebaseAnalytics.logEvent(
            eventName(LOGOUT),
            null,
        )
    }

    override fun logNotificationPermission(granted: Boolean) {
        firebaseAnalytics.logEvent(
            eventName(if (granted) NOTIFICATION_PERMISSION_ACCEPTED else NOTIFICATION_PERMISSION_DENIED),
            null,
        )
    }

    override fun logMediaModeClick(mode: String) {
        firebaseAnalytics.logEvent(eventName(MEDIA_MODE_CLICK)) {
            param(PARAMETER_MEDIA_TYPE, mode.lowercase())
        }
    }

    override fun logMediaMode(mode: String) {
        firebaseAnalytics.logEvent(eventName(MEDIA_MODE)) {
            param(PARAMETER_MEDIA_TYPE, mode.lowercase())
        }
    }

    override fun logShareArrival(
        type: String,
        result: String,
    ) {
        firebaseAnalytics.logEvent(eventName(SHARE_ARRIVAL)) {
            param(PARAMETER_MEDIA_TYPE, type.lowercase())
            param(PARAMETER_RESULT, result.lowercase())
        }
    }

    override fun logSearch(mode: String) {
        firebaseAnalytics.logEvent(eventName(SEARCH)) {
            param(PARAMETER_MODE, mode.lowercase())
        }
    }

    override fun logNoteAdd(type: String) {
        firebaseAnalytics.logEvent(eventName(NOTE_ADD)) {
            param(PARAMETER_TYPE, type.lowercase())
        }
    }

    override fun logNoteEdit(type: String) {
        firebaseAnalytics.logEvent(eventName(NOTE_EDIT)) {
            param(PARAMETER_TYPE, type.lowercase())
        }
    }

    override fun logNoteDelete(type: String) {
        firebaseAnalytics.logEvent(eventName(NOTE_DELETE)) {
            param(PARAMETER_TYPE, type.lowercase())
        }
    }

    override fun logVipGate(feature: String) {
        firebaseAnalytics.logEvent(eventName(VIP_GATE)) {
            param(PARAMETER_FEATURE, feature.lowercase())
        }
    }

    override fun logVipUpgrade(
        plan: String,
        source: String,
        flow: String,
    ) {
        firebaseAnalytics.logEvent(eventName(VIP_UPGRADE)) {
            param(PARAMETER_PLAN, plan.lowercase())
            param(PARAMETER_SOURCE, source)
            param(PARAMETER_FLOW, flow)
        }
    }

    override fun logVipUpsell(source: String) {
        firebaseAnalytics.logEvent(eventName(VIP_UPSELL)) {
            param(PARAMETER_SOURCE, source)
        }
    }

    override fun logShare(
        source: String,
        type: String?,
        method: String?,
        experiment: String?,
    ) {
        firebaseAnalytics.logEvent(eventName(SHARE)) {
            param(PARAMETER_SOURCE, source)
            type?.let { param(PARAMETER_TYPE, it.lowercase()) }
            method?.let { param(PARAMETER_METHOD, it) }
            experiment?.let { param(PARAMETER_EXPERIMENT, it) }
        }
    }

    override fun logShareOpen(
        source: String,
        type: String?,
    ) {
        firebaseAnalytics.logEvent(eventName(SHARE_OPEN)) {
            param(PARAMETER_SOURCE, source)
            type?.let { param(PARAMETER_TYPE, it.lowercase()) }
        }
    }

    override fun logSharePrompt(
        source: String,
        type: String?,
    ) {
        firebaseAnalytics.logEvent(eventName(SHARE_PROMPT)) {
            param(PARAMETER_SOURCE, source)
            type?.let { param(PARAMETER_TYPE, it.lowercase()) }
        }
    }

    override fun logFollow(action: String) {
        firebaseAnalytics.logEvent(eventName(SOCIAL_FOLLOW)) {
            param(PARAMETER_ACTION, action)
        }
    }

    override fun logFollowPerson(
        action: String,
        source: String,
    ) {
        firebaseAnalytics.logEvent(eventName(PERSON_FOLLOW)) {
            param(PARAMETER_ACTION, action)
            param(PARAMETER_SOURCE, source)
        }
    }

    override fun logHidePerson(
        action: String,
        source: String,
    ) {
        firebaseAnalytics.logEvent(eventName(PERSON_HIDE)) {
            param(PARAMETER_ACTION, action)
            param(PARAMETER_SOURCE, source)
        }
    }

    override fun logGettingStartedStart(done: Int) {
        firebaseAnalytics.logEvent(eventName(GETTING_STARTED_START)) {
            param(PARAMETER_DONE, done.toLong())
        }
    }

    override fun logGettingStartedOpen(
        done: Int,
        total: Int,
    ) {
        firebaseAnalytics.logEvent(eventName(GETTING_STARTED_OPEN)) {
            param(PARAMETER_DONE, done.toLong())
            param(PARAMETER_TOTAL, total.toLong())
        }
    }

    override fun logGettingStartedSkip(
        step: String,
        action: String,
    ) {
        firebaseAnalytics.logEvent(eventName(GETTING_STARTED_SKIP)) {
            param(PARAMETER_STEP, step)
            param(PARAMETER_ACTION, action)
        }
    }

    override fun logGettingStartedStep(
        step: String,
        source: String,
    ) {
        firebaseAnalytics.logEvent(eventName(GETTING_STARTED_STEP)) {
            param(PARAMETER_STEP, step)
            param(PARAMETER_SOURCE, source)
        }
    }

    override fun logGettingStartedEnd(
        outcome: String,
        skipped: Int,
    ) {
        firebaseAnalytics.logEvent(eventName(GETTING_STARTED_END)) {
            param(PARAMETER_OUTCOME, outcome)
            param(PARAMETER_SKIPPED, skipped.toLong())
        }
    }

    override fun logBlock(blocked: Boolean) {
        firebaseAnalytics.logEvent(eventName(SOCIAL_BLOCK)) {
            param(PARAMETER_ACTION, if (blocked) "block" else "unblock")
        }
    }

    override fun logTheme(theme: String) {
        firebaseAnalytics.logEvent(eventName(SETTINGS_THEME)) {
            param(PARAMETER_THEME, theme.lowercase())
        }
    }

    override fun logCoverImage(mediaType: String) {
        firebaseAnalytics.logEvent(eventName(SETTINGS_COVER_IMAGE)) {
            param(PARAMETER_MEDIA_TYPE, mediaType.lowercase())
        }
    }

    override fun logSettings(settings: String) {
        firebaseAnalytics.logEvent(eventName(SETTINGS_CHANGE)) {
            param(PARAMETER_SETTINGS, settings.lowercase())
        }
    }

    override fun logCalendarPeriod(action: String) {
        firebaseAnalytics.logEvent(eventName(CALENDAR_PERIOD)) {
            param(PARAMETER_ACTION, action)
        }
    }

    override fun logRecommendedMode(
        source: String,
        mode: String,
    ) {
        firebaseAnalytics.logEvent(eventName(RECOMMENDED_MODE)) {
            param(PARAMETER_SOURCE, source)
            param(PARAMETER_MODE, mode)
        }
    }

    override fun logFilter(
        id: String,
        set: Boolean,
        mode: String,
    ) {
        firebaseAnalytics.logEvent(eventName(FILTER_CHANGE)) {
            param(PARAMETER_ID, id)
            param(PARAMETER_ACTION, if (set) "set" else "reset")
            param(PARAMETER_MODE, mode.lowercase())
        }
    }

    override fun logLoginStart(source: String) {
        firebaseAnalytics.logEvent(eventName(LOGIN_START)) {
            param(PARAMETER_SOURCE, source)
        }
    }

    override fun logLoginFailed(error: String) {
        firebaseAnalytics.logEvent(eventName(LOGIN_FAIL)) {
            param(PARAMETER_ERROR, error)
        }
    }

    override fun logStreamingService(
        action: String,
        service: String,
    ) {
        firebaseAnalytics.logEvent(eventName(STREAMING_SERVICE)) {
            param(PARAMETER_ACTION, action)
            param(PARAMETER_SERVICE, service)
        }
    }

    override fun logLightsaber(
        ignited: Boolean,
        mediaType: String,
    ) {
        firebaseAnalytics.logEvent(eventName(EASTER_EGG_LIGHTSABER)) {
            param(PARAMETER_STATE, if (ignited) "on" else "off")
            param(PARAMETER_MEDIA_TYPE, mediaType)
        }
    }

    override fun logReportOpen(type: String) {
        firebaseAnalytics.logEvent(eventName(REPORT_OPEN)) {
            param(PARAMETER_TYPE, type)
        }
    }

    override fun logOfflineQueued(type: String) {
        firebaseAnalytics.logEvent(eventName(OFFLINE_QUEUED)) {
            param(PARAMETER_TYPE, type)
        }
    }

    override fun logOfflineReplayed(
        type: String,
        outcome: String,
    ) {
        firebaseAnalytics.logEvent(eventName(OFFLINE_REPLAYED)) {
            param(PARAMETER_TYPE, type)
            param(PARAMETER_OUTCOME, outcome)
        }
    }

    override fun logSpoilerReveal(type: String) {
        firebaseAnalytics.logEvent(eventName(SPOILER_REVEAL)) {
            param(PARAMETER_TYPE, type)
        }
    }

    override fun logReport(
        type: String,
        reason: String,
        outcome: String,
    ) {
        firebaseAnalytics.logEvent(eventName(REPORT_SEND)) {
            param(PARAMETER_TYPE, type)
            param(PARAMETER_REASON, reason)
            param(PARAMETER_OUTCOME, outcome)
        }
    }

    override fun logDrilldown(
        source: String,
        type: String?,
    ) {
        firebaseAnalytics.logEvent(eventName(STATS_DRILLDOWN)) {
            param(PARAMETER_SOURCE, source)
            type?.let { param(PARAMETER_TYPE, it) }
        }
    }

    override fun logSummaryDrilldown(
        source: String,
        type: String,
    ) {
        firebaseAnalytics.logEvent(eventName(SUMMARY_DRILLDOWN)) {
            param(PARAMETER_SOURCE, source)
            param(PARAMETER_TYPE, type)
        }
    }

    override fun logLink(
        source: String,
        target: String,
    ) {
        firebaseAnalytics.logEvent(eventName(LINK_OPEN)) {
            param(PARAMETER_SOURCE, source)
            param(PARAMETER_TARGET, target)
        }
    }

    override fun logBannerDismiss(
        id: String,
        value: String,
    ) {
        firebaseAnalytics.logEvent(eventName(BANNER_DISMISS)) {
            param(PARAMETER_ID, id)
            param(PARAMETER_VALUE, value)
        }
    }

    override fun logInsightsOpen(
        source: String,
        tab: String,
    ) {
        firebaseAnalytics.logEvent(eventName(INSIGHTS_OPEN)) {
            param(PARAMETER_SOURCE, source)
            param(PARAMETER_TAB, tab)
        }
    }

    override fun logInsightsTab(tab: String) {
        firebaseAnalytics.logEvent(eventName(INSIGHTS_TAB)) {
            param(PARAMETER_TAB, tab)
        }
    }

    override fun logLoreOpen(mediaType: String) {
        firebaseAnalytics.logEvent(eventName(LORE_OPEN)) {
            param(PARAMETER_MEDIA_TYPE, mediaType.lowercase())
        }
    }

    override fun logLoreTab(
        mediaType: String,
        tab: String,
    ) {
        firebaseAnalytics.logEvent(eventName(LORE_TAB)) {
            param(PARAMETER_MEDIA_TYPE, mediaType.lowercase())
            param(PARAMETER_TAB, tab)
        }
    }

    override fun logRecapOpen() {
        firebaseAnalytics.logEvent(eventName(RECAP_OPEN), null)
    }

    override fun logRecapTab(tab: String) {
        firebaseAnalytics.logEvent(eventName(RECAP_TAB)) {
            param(PARAMETER_TAB, tab)
        }
    }

    override fun logEpisodeTab(tab: String) {
        firebaseAnalytics.logEvent(eventName(EPISODE_TAB)) {
            param(PARAMETER_TAB, tab)
        }
    }

    override fun logEpisodeSwitch() {
        firebaseAnalytics.logEvent(eventName(EPISODE_SWITCH), null)
    }

    override fun logRecapChapter() {
        firebaseAnalytics.logEvent(eventName(RECAP_CHAPTER), null)
    }

    override fun logPersonEpisodes() {
        firebaseAnalytics.logEvent(eventName(PERSON_EPISODES), null)
    }

    override fun logAwardsOpen(
        source: String,
        type: String,
    ) {
        firebaseAnalytics.logEvent(eventName(AWARDS_OPEN)) {
            param(PARAMETER_SOURCE, source)
            param(PARAMETER_TYPE, type)
        }
    }

    override fun logRelatedMode(
        source: String,
        mode: String,
    ) {
        firebaseAnalytics.logEvent(eventName(RELATED_MODE)) {
            param(PARAMETER_SOURCE, source)
            param(PARAMETER_MODE, mode)
        }
    }

    override fun logLoreReveal(mediaType: String) {
        firebaseAnalytics.logEvent(eventName(LORE_REVEAL)) {
            param(PARAMETER_MEDIA_TYPE, mediaType.lowercase())
        }
    }

    override fun logSeasonalFilter(
        id: String,
        enabled: Boolean,
    ) {
        firebaseAnalytics.logEvent(eventName(SEASONAL_FILTER)) {
            param(PARAMETER_ID, id)
            param(PARAMETER_STATE, if (enabled) "enabled" else "disabled")
        }
    }
}

internal class FirebaseAnalyticsReactions(
    private val firebase: FirebaseAnalytics,
) : Analytics.Reactions {
    companion object Event {
        const val REACTIONS_ADD = "reactions_comment_add"
        const val REACTIONS_REMOVE = "reactions_comment_remove"
        const val MEDIA_REACTIONS_ADD = "reactions_media_add"
        const val MEDIA_REACTIONS_REMOVE = "reactions_media_remove"
    }

    init {
        require(eventName(REACTIONS_ADD).length <= EVENT_NAME_LIMIT) { EVENT_NAME_ERROR }
        require(eventName(REACTIONS_REMOVE).length <= EVENT_NAME_LIMIT) { EVENT_NAME_ERROR }
        require(eventName(MEDIA_REACTIONS_ADD).length <= EVENT_NAME_LIMIT) { EVENT_NAME_ERROR }
        require(eventName(MEDIA_REACTIONS_REMOVE).length <= EVENT_NAME_LIMIT) { EVENT_NAME_ERROR }
    }

    override fun logReactionAdd(
        reaction: String,
        source: String,
    ) {
        firebase.logEvent(eventName(REACTIONS_ADD)) {
            param(PARAMETER_REACTION, reaction.lowercase())
            param(PARAMETER_SOURCE, source.lowercase())
        }
    }

    override fun logReactionRemove(source: String) {
        firebase.logEvent(eventName(REACTIONS_REMOVE)) {
            param(PARAMETER_SOURCE, source.lowercase())
        }
    }

    override fun logMediaReactionAdd(
        reaction: String,
        mediaType: String,
        source: String?,
    ) {
        firebase.logEvent(eventName(MEDIA_REACTIONS_ADD)) {
            param(PARAMETER_REACTION, reaction.lowercase())
            param(PARAMETER_MEDIA_TYPE, mediaType.lowercase())
            source?.let { param(PARAMETER_SOURCE, it) }
        }
    }

    override fun logMediaReactionRemove(
        reaction: String,
        mediaType: String,
        source: String?,
    ) {
        firebase.logEvent(eventName(MEDIA_REACTIONS_REMOVE)) {
            param(PARAMETER_REACTION, reaction.lowercase())
            param(PARAMETER_MEDIA_TYPE, mediaType.lowercase())
            source?.let { param(PARAMETER_SOURCE, it) }
        }
    }
}

internal class FirebaseAnalyticsRatings(
    private val firebase: FirebaseAnalytics,
) : Analytics.Ratings {
    companion object Event {
        const val RATINGS_ADD = "ratings_add"
        const val RATINGS_REMOVE = "ratings_remove"
        const val RATINGS_CHANGE = "ratings_change"
        const val FAVORITES_ADD = "favorites_add"
        const val FAVORITES_REMOVE = "favorites_remove"
    }

    init {
        require(eventName(RATINGS_ADD).length <= EVENT_NAME_LIMIT) { EVENT_NAME_ERROR }
        require(eventName(RATINGS_REMOVE).length <= EVENT_NAME_LIMIT) { EVENT_NAME_ERROR }
        require(eventName(FAVORITES_ADD).length <= EVENT_NAME_LIMIT) { EVENT_NAME_ERROR }
        require(eventName(FAVORITES_REMOVE).length <= EVENT_NAME_LIMIT) { EVENT_NAME_ERROR }
        requireEventNames(RATINGS_CHANGE)
    }

    override fun logRatingAdd(
        rating: Int,
        mediaType: String,
        source: String?,
    ) {
        firebase.logEvent(eventName(RATINGS_ADD)) {
            param(PARAMETER_RATING, rating.toLong())
            param(PARAMETER_MEDIA_TYPE, mediaType.lowercase())
            source?.let { param(PARAMETER_SOURCE, it) }
        }
    }

    override fun logRatingChange(
        rating: Int,
        mediaType: String,
        source: String?,
    ) {
        firebase.logEvent(eventName(RATINGS_CHANGE)) {
            param(PARAMETER_RATING, rating.toLong())
            param(PARAMETER_MEDIA_TYPE, mediaType.lowercase())
            source?.let { param(PARAMETER_SOURCE, it) }
        }
    }

    override fun logRatingRemove(
        mediaType: String,
        source: String?,
    ) {
        firebase.logEvent(eventName(RATINGS_REMOVE)) {
            param(PARAMETER_MEDIA_TYPE, mediaType.lowercase())
            source?.let { param(PARAMETER_SOURCE, it) }
        }
    }

    override fun logFavoriteAdd(mediaType: String) {
        firebase.logEvent(eventName(FAVORITES_ADD)) {
            param(PARAMETER_MEDIA_TYPE, mediaType.lowercase())
        }
    }

    override fun logFavoriteRemove(
        mediaType: String,
        source: String,
    ) {
        firebase.logEvent(eventName(FAVORITES_REMOVE)) {
            param(PARAMETER_MEDIA_TYPE, mediaType.lowercase())
            param(PARAMETER_SOURCE, source.lowercase())
        }
    }
}

internal class FirebaseAnalyticsComments(
    private val firebase: FirebaseAnalytics,
) : Analytics.Comments {
    companion object Event {
        const val COMMENTS_ADD = "comments_add"
        const val COMMENTS_REMOVE = "comments_remove"
        const val COMMENTS_TRANSLATE = "comments_translate"
        const val COMMENTS_EDIT = "comments_edit"
        const val COMMENTS_FIRST_REVIEW_CTA = "comments_first_review_cta"
        const val COMMENTS_SPOILER_REVEAL = "comments_spoiler_reveal"
        const val COMMENTS_GIF_PICKER = "comments_gif_picker"
    }

    init {
        require(eventName(COMMENTS_ADD).length <= EVENT_NAME_LIMIT) { EVENT_NAME_ERROR }
        require(eventName(COMMENTS_REMOVE).length <= EVENT_NAME_LIMIT) { EVENT_NAME_ERROR }
        require(eventName(COMMENTS_TRANSLATE).length <= EVENT_NAME_LIMIT) { EVENT_NAME_ERROR }
        requireEventNames(
            COMMENTS_EDIT,
            COMMENTS_FIRST_REVIEW_CTA,
            COMMENTS_SPOILER_REVEAL,
            COMMENTS_GIF_PICKER,
        )
    }

    override fun logCommentAdd(
        mediaType: String,
        content: Analytics.CommentContent,
        hasUserTag: Boolean,
    ) {
        firebase.logEvent(eventName(COMMENTS_ADD)) {
            param(PARAMETER_MEDIA_TYPE, mediaType.lowercase())
            param(PARAMETER_CONTENT, content.parameterValue())
        }
    }

    override fun logReplyAdd(
        content: Analytics.CommentContent,
        hasUserTag: Boolean,
    ) {
        firebase.logEvent(eventName(COMMENTS_ADD)) {
            param(PARAMETER_CONTENT, content.parameterValue())
        }
    }

    override fun logCommentEdit(
        content: Analytics.CommentContent,
        hasUserTag: Boolean,
    ) {
        firebase.logEvent(eventName(COMMENTS_EDIT)) {
            param(PARAMETER_CONTENT, content.parameterValue())
        }
    }

    override fun logCommentRemove() {
        firebase.logEvent(
            eventName(COMMENTS_REMOVE),
            null,
        )
    }

    override fun logReplyRemove() {
        firebase.logEvent(
            eventName(COMMENTS_REMOVE),
            null,
        )
    }

    override fun logCommentTranslate(characters: Int) {
        firebase.logEvent(eventName(COMMENTS_TRANSLATE)) {
            param(PARAMETER_COUNT, characters.toLong())
        }
    }

    override fun logFirstReviewCta() {
        firebase.logEvent(
            eventName(COMMENTS_FIRST_REVIEW_CTA),
            null,
        )
    }

    override fun logSpoilerReveal() {
        firebase.logEvent(
            eventName(COMMENTS_SPOILER_REVEAL),
            null,
        )
    }

    override fun logGifPicker(
        action: String,
        source: String,
    ) {
        firebase.logEvent(eventName(COMMENTS_GIF_PICKER)) {
            param(PARAMETER_ACTION, action)
            param(PARAMETER_SOURCE, source)
        }
    }
}

internal class FirebaseAnalyticsProgress(
    private val firebase: FirebaseAnalytics,
) : Analytics.Progress {
    companion object Event {
        const val PROGRESS_WATCHED_ADD = "progress_watched_add"
        const val PROGRESS_WATCHED_REMOVE = "progress_watched_remove"
        const val PROGRESS_WATCHLIST_ADD = "progress_watchlist_add"
        const val PROGRESS_WATCHLIST_REMOVE = "progress_watchlist_remove"
        const val CHECKIN_START = "checkin_start"
        const val CHECKIN_STOP = "checkin_stop"
        const val PROGRESS_DROP = "progress_drop"
        const val RECOMMENDATION_HIDE = "recommendation_hide"
    }

    init {
        require(eventName(PROGRESS_WATCHED_ADD).length <= EVENT_NAME_LIMIT) { EVENT_NAME_ERROR }
        require(eventName(PROGRESS_WATCHED_REMOVE).length <= EVENT_NAME_LIMIT) { EVENT_NAME_ERROR }
        require(eventName(PROGRESS_WATCHLIST_ADD).length <= EVENT_NAME_LIMIT) { EVENT_NAME_ERROR }
        require(eventName(PROGRESS_WATCHLIST_REMOVE).length <= EVENT_NAME_LIMIT) { EVENT_NAME_ERROR }
        requireEventNames(CHECKIN_START, CHECKIN_STOP, PROGRESS_DROP, RECOMMENDATION_HIDE)
    }

    override fun logAddWatchedMedia(
        mediaType: String,
        source: String,
        date: String?,
    ) {
        firebase.logEvent(eventName(PROGRESS_WATCHED_ADD)) {
            param(PARAMETER_MEDIA_TYPE, mediaType.lowercase())
            param(PARAMETER_SOURCE, source.lowercase())
            param(PARAMETER_DATE, (date ?: "now").lowercase())
        }
    }

    override fun logRemoveWatchedMedia(
        mediaType: String,
        source: String,
    ) {
        firebase.logEvent(eventName(PROGRESS_WATCHED_REMOVE)) {
            param(PARAMETER_MEDIA_TYPE, mediaType.lowercase())
            param(PARAMETER_SOURCE, source.lowercase())
        }
    }

    override fun logAddWatchlistMedia(
        mediaType: String,
        source: String,
    ) {
        firebase.logEvent(eventName(PROGRESS_WATCHLIST_ADD)) {
            param(PARAMETER_MEDIA_TYPE, mediaType.lowercase())
            param(PARAMETER_SOURCE, source.lowercase())
        }
    }

    override fun logRemoveWatchlistMedia(
        mediaType: String,
        source: String,
    ) {
        firebase.logEvent(eventName(PROGRESS_WATCHLIST_REMOVE)) {
            param(PARAMETER_MEDIA_TYPE, mediaType.lowercase())
            param(PARAMETER_SOURCE, source.lowercase())
        }
    }

    override fun logCheckInStart(mediaType: String) {
        firebase.logEvent(eventName(CHECKIN_START)) {
            param(PARAMETER_MEDIA_TYPE, mediaType.lowercase())
        }
    }

    override fun logCheckInStop(mediaType: String) {
        firebase.logEvent(eventName(CHECKIN_STOP)) {
            param(PARAMETER_MEDIA_TYPE, mediaType.lowercase())
        }
    }

    override fun logDrop(mediaType: String) {
        firebase.logEvent(eventName(PROGRESS_DROP)) {
            param(PARAMETER_MEDIA_TYPE, mediaType.lowercase())
        }
    }

    override fun logHideRecommendation(mediaType: String) {
        firebase.logEvent(eventName(RECOMMENDATION_HIDE)) {
            param(PARAMETER_MEDIA_TYPE, mediaType.lowercase())
        }
    }
}

internal class FirebaseAnalyticsTrivia(
    private val firebase: FirebaseAnalytics,
) : Analytics.Trivia {
    companion object Event {
        const val TRIVIA_SCREEN = "trivia"
    }

    override fun logScreenView(source: String) {
        firebase.logEvent(eventName(TRIVIA_SCREEN)) {
            param(PARAMETER_SOURCE, source.lowercase())
        }
    }
}

internal class FirebaseAnalyticsPlayback(
    private val firebase: FirebaseAnalytics,
) : Analytics.Playback {
    companion object Event {
        const val PLEX_PLAY_START = "plex_play_start"
        const val PLEX_PLAY_STOP = "plex_play_stop"
        const val MEDIA_TRAILER = "media_trailer"
        const val MEDIA_EXTRAS = "media_extras"
        const val MEDIA_SOUNDTRACK = "media_soundtrack"
        const val MEDIA_STREAM_ON = "media_stream_on"
    }

    init {
        requireEventNames(MEDIA_TRAILER, MEDIA_EXTRAS, MEDIA_SOUNDTRACK, MEDIA_STREAM_ON)
    }

    override fun logPlaybackStart(mediaType: String) {
        firebase.logEvent(eventName(PLEX_PLAY_START)) {
            param(PARAMETER_MEDIA_TYPE, mediaType.lowercase())
        }
    }

    override fun logPlaybackStop(mediaType: String) {
        firebase.logEvent(eventName(PLEX_PLAY_STOP)) {
            param(PARAMETER_MEDIA_TYPE, mediaType.lowercase())
        }
    }

    override fun logTrailer(slug: String) {
        firebase.logEvent(eventName(MEDIA_TRAILER)) {
            param(PARAMETER_SLUG, slug)
        }
    }

    override fun logExtras(
        slug: String,
        type: String,
    ) {
        firebase.logEvent(eventName(MEDIA_EXTRAS)) {
            param(PARAMETER_SLUG, slug)
            param(PARAMETER_TYPE, type.lowercase())
        }
    }

    override fun logSoundtrack(
        source: String,
        position: Int,
        matchedOn: String,
    ) {
        firebase.logEvent(eventName(MEDIA_SOUNDTRACK)) {
            param(PARAMETER_SOURCE, source)
            param(PARAMETER_POSITION, position.toLong())
            param(PARAMETER_MATCHED_ON, matchedOn)
        }
    }

    override fun logStreamOn(source: String) {
        firebase.logEvent(eventName(MEDIA_STREAM_ON)) {
            param(PARAMETER_SOURCE, source)
        }
    }
}

internal class FirebaseAnalyticsLists(
    private val firebase: FirebaseAnalytics,
) : Analytics.Lists {
    companion object Event {
        const val LISTS_ITEM_ADD = "lists_item_add"
        const val LISTS_ITEM_REMOVE = "lists_item_remove"
        const val LISTS_CREATE = "lists_create"
        const val LISTS_EDIT = "lists_edit"
        const val LISTS_DELETE = "lists_delete"
        const val LISTS_LIKE = "lists_like"
        const val LISTS_UNLIKE = "lists_unlike"
        const val LISTS_COLLABORATOR = "lists_collaborator"
        const val SMART_LISTS_CREATE = "smart_lists_create"
        const val SMART_LISTS_UPDATE = "smart_lists_update"
        const val SMART_LISTS_DELETE = "smart_lists_delete"
        const val LISTS_SORT = "lists_sort"
        const val LISTS_SHARED_BY_OPEN = "lists_shared_by_open"
    }

    init {
        requireEventNames(
            LISTS_ITEM_ADD,
            LISTS_ITEM_REMOVE,
            LISTS_CREATE,
            LISTS_EDIT,
            LISTS_DELETE,
            LISTS_LIKE,
            LISTS_COLLABORATOR,
            LISTS_UNLIKE,
            SMART_LISTS_CREATE,
            SMART_LISTS_UPDATE,
            SMART_LISTS_DELETE,
            LISTS_SORT,
            LISTS_SHARED_BY_OPEN,
        )
    }

    override fun logListItemAdd() = log(LISTS_ITEM_ADD)

    override fun logListItemRemove() = log(LISTS_ITEM_REMOVE)

    override fun logListCreate() = log(LISTS_CREATE)

    override fun logListEdit() = log(LISTS_EDIT)

    override fun logListDelete() = log(LISTS_DELETE)

    override fun logListLike(liked: Boolean) = log(if (liked) LISTS_LIKE else LISTS_UNLIKE)

    override fun logListCollaborator(action: String) {
        firebase.logEvent(eventName(LISTS_COLLABORATOR)) {
            param(PARAMETER_ACTION, action)
        }
    }

    override fun logSmartListCreate() = log(SMART_LISTS_CREATE)

    override fun logSmartListUpdate() = log(SMART_LISTS_UPDATE)

    override fun logSmartListDelete() = log(SMART_LISTS_DELETE)

    override fun logListSort(
        sortBy: String,
        sortHow: String,
    ) {
        firebase.logEvent(eventName(LISTS_SORT)) {
            param(PARAMETER_SORT_BY, sortBy)
            param(PARAMETER_SORT_HOW, sortHow)
        }
    }

    override fun logSharedByOpen() = log(LISTS_SHARED_BY_OPEN)

    private fun log(name: String) {
        firebase.logEvent(eventName(name), null)
    }
}

internal class FirebaseAnalyticsMixtape(
    private val firebase: FirebaseAnalytics,
) : Analytics.Mixtape {
    companion object Event {
        const val MIXTAPE_OPEN = "mixtape_open"
        const val MIXTAPE_PICK = "mixtape_pick"
        const val MIXTAPE_NO_FITS = "mixtape_no_fits"
        const val MIXTAPE_MIX = "mixtape_mix"
        const val MIXTAPE_RESULT = "mixtape_result"
    }

    init {
        requireEventNames(MIXTAPE_OPEN, MIXTAPE_PICK, MIXTAPE_NO_FITS, MIXTAPE_MIX, MIXTAPE_RESULT)
    }

    override fun logOpen(
        source: String,
        type: String,
    ) {
        firebase.logEvent(eventName(MIXTAPE_OPEN)) {
            param(PARAMETER_SOURCE, source)
            param(PARAMETER_TYPE, type)
        }
    }

    override fun logPick(
        source: String,
        type: String,
        picks: Int,
    ) {
        firebase.logEvent(eventName(MIXTAPE_PICK)) {
            param(PARAMETER_SOURCE, source)
            param(PARAMETER_TYPE, type)
            param(PARAMETER_PICKS, picks.toLong())
        }
    }

    override fun logNoFits(
        type: String,
        picks: Int,
    ) {
        firebase.logEvent(eventName(MIXTAPE_NO_FITS)) {
            param(PARAMETER_TYPE, type)
            param(PARAMETER_PICKS, picks.toLong())
        }
    }

    override fun logMix(
        type: String,
        picks: Int,
        fits: Int,
    ) {
        firebase.logEvent(eventName(MIXTAPE_MIX)) {
            param(PARAMETER_TYPE, type)
            param(PARAMETER_PICKS, picks.toLong())
            param(PARAMETER_FITS, fits.toLong())
        }
    }

    override fun logResult(
        action: String,
        position: Int,
        type: String,
    ) {
        firebase.logEvent(eventName(MIXTAPE_RESULT)) {
            param(PARAMETER_ACTION, action)
            param(PARAMETER_POSITION, position.toLong())
            param(PARAMETER_TYPE, type)
        }
    }
}

internal class FirebaseAnalyticsToday(
    private val firebase: FirebaseAnalytics,
) : Analytics.Today {
    companion object Event {
        const val TODAY_OPEN = "today_open"
        const val TODAY_STORY = "today_story"
        const val TODAY_CLOSE = "today_close"
        const val TODAY_ACTION = "today_action"
        const val TODAY_GROUPING = "today_grouping"
        const val TODAY_DAY = "today_day"
    }

    init {
        requireEventNames(TODAY_OPEN, TODAY_STORY, TODAY_CLOSE, TODAY_ACTION, TODAY_GROUPING, TODAY_DAY)
    }

    override fun logOpen(
        source: String,
        hasUnseen: Boolean,
    ) {
        firebase.logEvent(eventName(TODAY_OPEN)) {
            param(PARAMETER_SOURCE, source)
            param(PARAMETER_STATE, if (hasUnseen) "unseen" else "seen")
        }
    }

    override fun logStory(type: String) {
        firebase.logEvent(eventName(TODAY_STORY)) {
            param(PARAMETER_TYPE, type)
        }
    }

    override fun logClose(
        reason: String,
        durationMs: Long,
        frames: Int,
        groups: Int,
    ) {
        firebase.logEvent(eventName(TODAY_CLOSE)) {
            param(PARAMETER_REASON, reason)
            param(PARAMETER_DURATION, durationMs)
            param(PARAMETER_FRAMES, frames.toLong())
            param(PARAMETER_GROUPS, groups.toLong())
        }
    }

    override fun logAction(
        action: String,
        frame: String,
    ) {
        firebase.logEvent(eventName(TODAY_ACTION)) {
            param(PARAMETER_ACTION, action)
            param(PARAMETER_FRAME, frame)
        }
    }

    override fun logGrouping(grouping: String) {
        firebase.logEvent(eventName(TODAY_GROUPING)) {
            param(PARAMETER_GROUPING, grouping)
        }
    }

    override fun logDay(day: String) {
        firebase.logEvent(eventName(TODAY_DAY)) {
            param(PARAMETER_DAY, day)
        }
    }
}

internal class FirebaseAnalyticsVip(
    private val firebase: FirebaseAnalytics,
) : Analytics.Vip {
    companion object Event {
        const val VIP_UPSELL_SEEN = "vip_upsell_seen"
        const val VIP_VIEW = "vip_view"
        const val VIP_CHECKOUT_CANCEL = "vip_checkout_cancel"
        const val VIP_CHECKOUT_FAIL = "vip_checkout_fail"
        const val VIP_CONFIRMED = "vip_confirmed"
        const val VIP_CONFIRM_FAIL = "vip_confirm_fail"
    }

    init {
        requireEventNames(
            VIP_UPSELL_SEEN,
            VIP_VIEW,
            VIP_CHECKOUT_CANCEL,
            VIP_CHECKOUT_FAIL,
            VIP_CONFIRMED,
            VIP_CONFIRM_FAIL,
        )
    }

    override fun logUpsellImpression(source: String) {
        firebase.logEvent(eventName(VIP_UPSELL_SEEN)) {
            param(PARAMETER_SOURCE, source)
        }
    }

    override fun logView(
        source: String,
        flow: String,
    ) {
        firebase.logEvent(eventName(VIP_VIEW)) {
            param(PARAMETER_SOURCE, source)
            param(PARAMETER_FLOW, flow)
        }
    }

    override fun logCheckoutCanceled(
        plan: String,
        source: String,
        flow: String,
    ) {
        firebase.logEvent(eventName(VIP_CHECKOUT_CANCEL)) {
            purchaseParams(plan, source, flow)
        }
    }

    override fun logCheckoutFailed(
        plan: String,
        source: String,
        flow: String,
        error: String,
    ) {
        firebase.logEvent(eventName(VIP_CHECKOUT_FAIL)) {
            purchaseParams(plan, source, flow)
            param(PARAMETER_ERROR, error)
        }
    }

    override fun logConfirmed(
        plan: String,
        source: String,
        flow: String,
    ) {
        firebase.logEvent(eventName(VIP_CONFIRMED)) {
            purchaseParams(plan, source, flow)
        }
    }

    override fun logConfirmFailed(
        plan: String,
        source: String,
        flow: String,
        error: String,
    ) {
        firebase.logEvent(eventName(VIP_CONFIRM_FAIL)) {
            purchaseParams(plan, source, flow)
            param(PARAMETER_ERROR, error)
        }
    }

    private fun ParametersBuilder.purchaseParams(
        plan: String,
        source: String,
        flow: String,
    ) {
        param(PARAMETER_PLAN, plan.lowercase())
        param(PARAMETER_SOURCE, source)
        param(PARAMETER_FLOW, flow)
    }
}
