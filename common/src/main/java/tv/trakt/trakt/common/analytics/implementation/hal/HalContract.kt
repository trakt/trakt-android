package tv.trakt.trakt.common.analytics.implementation.hal

import tv.trakt.trakt.common.analytics.Analytics

/**
 * Event names and dim keys accepted by HAL.
 * HAL refuses the whole batch on an unknown event name, so new names must be allowlisted
 * in trakt-workers `EVENT_CONTRACTS.ts` before a client emits them.
 */
internal object HalContract {
    const val EVENT_PAGE_VIEW = "page_view"
    const val EVENT_CTA = "cta"
    const val EVENT_DISCOVER_MODE = "discover-mode"
    const val EVENT_SHARE_ARRIVAL = "share.arrival"
    const val EVENT_SEARCH = "action.search"
    const val EVENT_REACT = "action.react"
    const val EVENT_RATE = "media-action.rate"
    const val EVENT_ADD_COMMENT = "media-action.add-comment"
    const val EVENT_DELETE_COMMENT = "media-action.delete-comment"
    const val EVENT_MARK_AS_WATCHED = "media-action.mark-as-watched"
    const val EVENT_WATCHLIST = "media-action.watchlist"
    const val EVENT_CHECK_IN = "media-action.check-in"
    const val EVENT_LIST = "media-action.list"
    const val EVENT_LIST_CREATE = "list-action.create"
    const val EVENT_LIST_EDIT = "list-action.edit"
    const val EVENT_LIST_DELETE = "list-action.delete"
    const val EVENT_LIST_LIKE = "list-action.like"
    const val EVENT_LIST_COLLABORATOR = "list-action.collaborator"
    const val EVENT_SMART_LIST_CREATE = "smart-list-action.create"
    const val EVENT_SMART_LIST_UPDATE = "smart-list-action.update"
    const val EVENT_SMART_LIST_DELETE = "smart-list-action.delete"
    const val EVENT_VIP_UPGRADE = "vip-action.vip-upgrade"
    const val EVENT_TODAY_OPEN = "today.open"
    const val EVENT_TODAY_STORY = "today.story"
    const val EVENT_TODAY_CLOSE = "today.close"
    const val EVENT_TODAY_ACTION = "today.action"
    const val EVENT_TODAY_GROUPING = "today.grouping"
    const val EVENT_TODAY_DAY = "today.day"
    const val EVENT_VIP_UPSELL = "action.vip-upsell"
    const val EVENT_VIP_GATE = "vip-action.vip-gate"
    const val EVENT_ADD_NOTE = "media-action.add-note"
    const val EVENT_EDIT_NOTE = "media-action.edit-note"
    const val EVENT_DELETE_NOTE = "media-action.delete-note"
    const val EVENT_VIP_UPSELL_IMPRESSION = "action.vip-upsell-impression"
    const val EVENT_VIP_VIEW = "vip-action.vip-view"
    const val EVENT_VIP_CHECKOUT_CANCELED = "vip-action.checkout-canceled"
    const val EVENT_VIP_CHECKOUT_FAILED = "vip-action.checkout-failed"
    const val EVENT_VIP_CONFIRMED = "vip-action.vip-confirmed"
    const val EVENT_VIP_CONFIRM_FAILED = "vip-action.confirm-failed"
    const val EVENT_SHARE = "action.share"
    const val EVENT_SHARE_OPEN = "share.open"
    const val EVENT_SHARE_PROMPT = "share.prompt"
    const val EVENT_THEME = "action.theme"
    const val EVENT_FILTER = "action.filter"
    const val EVENT_FOLLOW = "follow-action.follow"
    const val EVENT_FOLLOW_PERSON = "follow-action.person"
    const val EVENT_HIDE_PERSON = "follow-action.hide-person"
    const val EVENT_GETTING_STARTED_START = "getting-started.start"
    const val EVENT_GETTING_STARTED_OPEN = "getting-started.open"
    const val EVENT_GETTING_STARTED_SKIP = "getting-started.skip"
    const val EVENT_GETTING_STARTED_STEP = "getting-started.step"
    const val EVENT_GETTING_STARTED_END = "getting-started.end"
    const val EVENT_BLOCK = "user-action.block"
    const val EVENT_COVER_IMAGE = "user-action.cover-image"
    const val EVENT_SETTINGS = "user-action.settings"
    const val EVENT_CALENDAR_PERIOD = "calendar-action.period"
    const val EVENT_RECOMMENDED_MODE = "recommendations.recommended-mode"
    const val EVENT_LIST_SORT = "list-action.sort"
    const val EVENT_SHARED_BY_OPEN = "list-action.shared-by-open"
    const val EVENT_DROP = "media-action.drop"
    const val EVENT_HIDE_RECOMMENDATION = "media-action.hide-recommendation"
    const val EVENT_TRAILER = "media-action.trailer"
    const val EVENT_EXTRAS = "media-action.extras"
    const val EVENT_SOUNDTRACK = "media-action.soundtrack"
    const val EVENT_STREAM_ON = "media-action.stream-on"
    const val EVENT_FAVORITE = "media-action.favorite"
    const val EVENT_LOGIN_START = "auth-action.login-start"
    const val EVENT_LOGIN_COMPLETE = "auth-action.login-complete"
    const val EVENT_LOGIN_FAILED = "auth-action.login-failed"
    const val EVENT_LOGOUT = "auth-action.logout"
    const val EVENT_STREAMING_SERVICE = "streaming-action.service"
    const val EVENT_REPORT_OPEN = "action.report-open"
    const val EVENT_OFFLINE_QUEUED = "offline.queued"
    const val EVENT_OFFLINE_REPLAYED = "offline.replayed"
    const val EVENT_REPORT = "action.report"
    const val EVENT_SPOILER_REVEAL = "action.spoiler-reveal"
    const val EVENT_GIF_PICKER = "action.gif-picker"
    const val EVENT_DRILLDOWN = "action.drilldown"
    const val EVENT_SUMMARY_DRILLDOWN = "action.summary-drilldown"
    const val EVENT_LINK = "action.link"
    const val EVENT_BANNER_DISMISS = "banner-action.dismiss"
    const val EVENT_SEASONAL_FILTER = "seasonal-action.filter"
    const val EVENT_INSIGHTS_OPEN = "insights.open"
    const val EVENT_INSIGHTS_TAB = "insights.tab"
    const val EVENT_MOVIE_LORE_OPEN = "movie-lore.open"
    const val EVENT_MOVIE_LORE_TAB = "movie-lore.tab"
    const val EVENT_MOVIE_LORE_REVEAL = "movie-lore.reveal"
    const val EVENT_SHOW_LORE_OPEN = "show-lore.open"
    const val EVENT_SHOW_LORE_TAB = "show-lore.tab"
    const val EVENT_SHOW_LORE_REVEAL = "show-lore.reveal"
    const val EVENT_RECAP_OPEN = "recap.open"
    const val EVENT_RECAP_TAB = "recap.tab"
    const val EVENT_RECAP_CHAPTER = "recap.chapter"
    const val EVENT_EPISODE_TAB = "episode.tab"
    const val EVENT_EPISODE_SWITCH = "episode.switch"
    const val EVENT_AWARDS = "media-action.awards"
    const val EVENT_PERSON_EPISODES = "media-action.person-episodes"
    const val EVENT_RELATED_MODE = "recommendations.related-mode"
    const val EVENT_MIXTAPE_OPEN = "mixtape.open"
    const val EVENT_MIXTAPE_PICK = "mixtape.pick"
    const val EVENT_MIXTAPE_NO_FITS = "mixtape.no-fits"
    const val EVENT_MIXTAPE_MIX = "mixtape.mix"
    const val EVENT_MIXTAPE_RESULT = "mixtape.result"

    const val DIM_ROUTE = "route"
    const val DIM_SOURCE = "source"
    const val DIM_SET = "set"
    const val DIM_STEP = "step"
    const val DIM_EXPERIMENT = "experiment"
    const val DIM_METHOD = "method"
    const val DIM_MODE = "mode"
    const val DIM_FEATURE = "feature"
    const val DIM_TYPE = "type"
    const val DIM_MENTIONS = "mentions"
    const val DIM_OUTCOME = "outcome"
    const val DIM_ACTION = "action"
    const val DIM_PLAN = "plan"
    const val DIM_FLOW = "flow"
    const val DIM_ERROR = "error"
    const val DIM_STATE = "state"
    const val DIM_REASON = "reason"
    const val DIM_FRAME = "frame"
    const val DIM_GROUPING = "grouping"
    const val DIM_DAY = "day"
    const val DIM_THEME = "theme"
    const val DIM_SETTINGS = "settings"
    const val DIM_ID = "id"
    const val DIM_SLUG = "slug"
    const val DIM_SORT_BY = "sortBy"
    const val DIM_SORT_HOW = "sortHow"
    const val DIM_SERVICE = "service"
    const val DIM_TARGET = "target"
    const val DIM_TAB = "tab"
    const val DIM_VALUE = "value"
    const val DIM_POSITION = "position"
    const val DIM_MATCHED_ON = "matched_on"

    const val METRIC_RATING = "rating"
    const val METRIC_DURATION = "duration"
    const val METRIC_FRAMES = "frames"
    const val METRIC_GROUPS = "groups"
    const val METRIC_PICKS = "picks"
    const val METRIC_FITS = "fits"
    const val METRIC_DONE = "done"
    const val METRIC_TOTAL = "total"
    const val METRIC_SKIPPED = "skipped"
}

internal fun halMediaMode(mode: String): String? {
    return when (mode.lowercase()) {
        "media" -> "media"
        "show", "shows" -> "show"
        "movie", "movies" -> "movie"
        else -> null
    }
}

internal fun halSearchMode(mode: String): String? {
    return when (val normalized = mode.lowercase()) {
        "people", "lists" -> normalized
        else -> halMediaMode(normalized)
    }
}

internal fun halUserType(vip: String?): String? {
    return when (vip?.lowercase()) {
        "true" -> "vip"
        "false" -> "standard"
        else -> null
    }
}

internal fun halCommentType(content: Analytics.CommentContent): String {
    return when (content) {
        Analytics.CommentContent.Text -> "text"
        Analytics.CommentContent.Gif -> "gif"
        Analytics.CommentContent.TextAndGif -> "text-and-gif"
    }
}
