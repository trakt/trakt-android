package tv.trakt.trakt.common.analytics

/**
 * Analytics interface for logging events.
 */
interface Analytics {
    val reactions: Reactions
    val ratings: Ratings
    val comments: Comments
    val progress: Progress
    val trivia: Trivia
    val playback: Playback
    val lists: Lists
    val today: Today
    val mixtape: Mixtape
    val vip: Vip

    /**
     * Sets the user ID for analytics.
     */
    fun setUserId(userId: String?)

    /**
     * Sets a user property for analytics.
     */
    fun setUserProperty(
        key: String,
        value: String?,
    )

    /**
     * Logs a screen view event.
     */
    fun logScreenView(screenName: String)

    /**
     * Logs a user login event.
     * @param source The redirect that delivered the authorization code.
     */
    fun logUserLogin(source: String)

    /**
     * Logs a user logout event.
     */
    fun logUserLogout()

    /**
     * Logs the answer to the system notification permission prompt.
     */
    fun logNotificationPermission(granted: Boolean)

    /**
     * Logs a click on the media mode.
     */
    fun logMediaModeClick(mode: String)

    /**
     * Logs the current media mode.
     */
    fun logMediaMode(mode: String)

    /**
     * Logs the arrival on a shared link and whether the sharer was credited.
     * @param type The shared item type (movie, show, person).
     * @param result The credit result (recorded, duplicate, anonymous, uncredited, ...).
     */
    fun logShareArrival(
        type: String,
        result: String,
    )

    /**
     * Logs a search for a non-empty query, whether or not it returned results.
     * @param mode The searched catalogue (media, show, movie, people, lists).
     */
    fun logSearch(mode: String)

    /**
     * Logs the start of a VIP purchase flow.
     * @param plan The plan duration (monthly, yearly, two_years).
     * @param source The upsell that opened the paywall.
     * @param flow The purchase kind (new, renew, switch).
     */
    fun logVipUpgrade(
        plan: String,
        source: String,
        flow: String,
    )

    /**
     * Logs a tap on a VIP upsell entry point.
     * @param source The entry point (home, discover, lists, show-details, ...).
     */
    fun logVipUpsell(source: String)

    /**
     * Logs adding a note to a movie or show.
     * @param type The note kind (favorites, note).
     */
    fun logNoteAdd(type: String)

    /**
     * Logs editing a note on a movie or show.
     * @param type The note kind (favorites, note).
     */
    fun logNoteEdit(type: String)

    /**
     * Logs deleting a note from a movie or show.
     * @param type The note kind (favorites, note).
     */
    fun logNoteDelete(type: String)

    /**
     * Logs a free user hitting a VIP usage limit.
     * @param feature The limited feature (notes).
     */
    fun logVipGate(feature: String)

    /**
     * Logs sharing a link through the system share sheet.
     * @param source The shared surface (media, episode, person, profile, user-list).
     * @param type The shared media type, or own/other for profiles.
     * @param experiment The running experiment and variant (share-icon:test).
     */
    fun logShare(
        source: String,
        type: String?,
        method: String? = null,
        experiment: String? = null,
    )

    /**
     * Logs opening the share panel.
     */
    fun logShareOpen(
        source: String,
        type: String?,
    )

    /**
     * Logs showing a card that offers to share a title.
     */
    fun logSharePrompt(
        source: String,
        type: String?,
    )

    /**
     * Logs following, unfollowing or cancelling a follow request.
     * @param action The follow action (follow, unfollow, cancel-follow-request).
     */
    fun logFollow(action: String)

    /**
     * Logs following or unfollowing a cast or crew member.
     * @param action The follow action (follow, unfollow).
     */
    fun logFollowPerson(
        action: String,
        source: String,
    )

    /**
     * Logs hiding a suggested cast or crew member.
     * @param action The hide action (hide, undo).
     */
    fun logHidePerson(
        action: String,
        source: String,
    )

    /**
     * Logs the getting started walkthrough being started for an account.
     * @param done Steps already complete when the set started.
     */
    fun logGettingStartedStart(done: Int)

    /**
     * Logs opening the getting started steps drawer.
     */
    fun logGettingStartedOpen(
        done: Int,
        total: Int,
    )

    /**
     * Logs skipping or restoring a getting started step.
     * @param action The skip action (skip, undo).
     */
    fun logGettingStartedSkip(
        step: String,
        action: String,
    )

    /**
     * Logs a getting started step completing.
     * @param source What confirmed it (action, account).
     */
    fun logGettingStartedStep(
        step: String,
        source: String,
    )

    /**
     * Logs the getting started walkthrough ending.
     * @param outcome How it ended (complete, retire).
     */
    fun logGettingStartedEnd(
        outcome: String,
        skipped: Int,
    )

    /**
     * Logs blocking or unblocking a user.
     */
    fun logBlock(blocked: Boolean)

    /**
     * Logs changing the app theme.
     * @param theme The selected theme (system, light, dark).
     */
    fun logTheme(theme: String)

    /**
     * Logs setting the profile cover image.
     * @param mediaType The cover image source type (movie, show).
     */
    fun logCoverImage(mediaType: String)

    /**
     * Logs saving a settings change.
     * @param settings The settings group that changed (profile, theme, ...).
     */
    fun logSettings(settings: String)

    /**
     * Logs moving the calendar period.
     * @param action The period change (next, previous, reset).
     */
    fun logCalendarPeriod(action: String)

    /**
     * Logs switching the Recommended list between released and upcoming titles.
     * @param source The screen name (home, all_discover_recommended).
     * @param mode The selected mode (out-now, coming-soon).
     */
    fun logRecommendedMode(
        source: String,
        mode: String,
    )

    /**
     * Logs setting or resetting one discovery filter.
     * @param id The filter key (genres, years, runtimes, ...).
     * @param set Whether the filter now has a value.
     * @param mode The filter sheet mode (simple, advanced).
     */
    fun logFilter(
        id: String,
        set: Boolean,
        mode: String,
    )

    /**
     * Logs the start of sign-in.
     * @param source The entry point (landing-login, landing-get-started, navbar, redirect).
     */
    fun logLoginStart(source: String)

    /**
     * Logs a sign-in that failed after the user returned from the browser.
     * @param error A short error code, never a message.
     */
    fun logLoginFailed(error: String)

    /**
     * Logs an action on a connected streaming service.
     * @param action The action (connect, sync, unlink).
     * @param service The streaming service id.
     */
    fun logStreamingService(
        action: String,
        service: String,
    )

    /**
     * Logs opening the report sheet.
     * @param type The reported item type (comment, movie, show, episode).
     */
    fun logReportOpen(type: String)

    /**
     * Logs a tracking action saved to the offline queue.
     * @param type The queued action (history:add, watchlist:remove, ...).
     */
    fun logOfflineQueued(type: String)

    /**
     * Logs the result of replaying a queued offline action.
     * @param type The replayed action (history:add, watchlist:remove, ...).
     * @param outcome The replay result (done, failed).
     */
    fun logOfflineReplayed(
        type: String,
        outcome: String,
    )

    /**
     * Logs revealing a blurred spoiler outside comments, such as an episode count.
     * @param type The revealed media type (show).
     */
    fun logSpoilerReveal(type: String)

    /**
     * Logs the outcome of sending a report.
     * @param type The reported item type (comment, movie, show, episode).
     * @param reason The fixed report reason key, never the message.
     * @param outcome The result (sent, already-reported, rate-limited, unknown).
     */
    fun logReport(
        type: String,
        reason: String,
        outcome: String,
    )

    /**
     * Logs opening a drilldown surface.
     * @param source The surface (stats, leaderboard, credits, credits-history).
     * @param type The surface kind, when the surface has several.
     */
    fun logDrilldown(
        source: String,
        type: String?,
    )

    /**
     * Logs opening a drilldown surface on a media summary.
     * @param source The surface (watch-state).
     * @param type The surface kind (show, season).
     */
    fun logSummaryDrilldown(
        source: String,
        type: String,
    )

    /**
     * Logs opening a promotional link, such as a banner.
     * @param source The surface the link lives on (mir-banner).
     * @param target The opened route.
     */
    fun logLink(
        source: String,
        target: String,
    )

    /**
     * Logs dismissing a banner.
     * @param id The banner id (month-in-review).
     * @param value The banner period that was dismissed.
     */
    fun logBannerDismiss(
        id: String,
        value: String,
    )

    /**
     * Logs opening the Insights screen of a movie or show.
     * @param source How the screen was opened (card).
     * @param tab The tab shown on open (sentiment, reality-check).
     */
    fun logInsightsOpen(
        source: String,
        tab: String,
    )

    /**
     * Logs switching tabs on the Insights screen.
     * @param tab The selected tab (sentiment, reality-check).
     */
    fun logInsightsTab(tab: String)

    /**
     * Logs opening the Before you watch sheet of a movie or show.
     * @param mediaType The details media type (movie, show).
     */
    fun logLoreOpen(mediaType: String)

    /**
     * Logs switching tabs on the Before you watch sheet.
     * @param mediaType The details media type (movie, show).
     * @param tab The selected tab (setup, lore).
     */
    fun logLoreTab(
        mediaType: String,
        tab: String,
    )

    /**
     * Logs revealing the recap of an unwatched earlier title on the Before you watch sheet.
     * @param mediaType The details media type (movie, show).
     */
    fun logLoreReveal(mediaType: String)

    /**
     * Logs opening the season recap of a show.
     */
    fun logRecapOpen()

    /**
     * Logs switching tabs on the season recap.
     * @param tab The selected tab (recap, story).
     */
    fun logRecapTab(tab: String)

    /**
     * Logs switching tabs on the episode details.
     * @param tab The selected tab (info, reviews, episodes).
     */
    fun logEpisodeTab(tab: String)

    /**
     * Logs switching to another episode in place on the episode details.
     */
    fun logEpisodeSwitch()

    /**
     * Logs expanding an In depth chapter on the season recap.
     */
    fun logRecapChapter()

    /**
     * Logs opening the awards screen of a title.
     * @param source What opened it (chip).
     * @param type The details media type (movie, show).
     */
    fun logAwardsOpen(
        source: String,
        type: String,
    )

    /**
     * Logs opening the episodes a person is credited on in a show.
     */
    fun logPersonEpisodes()

    /**
     * Logs switching the related titles mode on a details screen.
     * @param source The details screen name (movie_details, show_details, episode_details).
     * @param mode The selected mode (personal, standard).
     */
    fun logRelatedMode(
        source: String,
        mode: String,
    )

    /**
     * Logs toggling the seasonal theme and its discover filters.
     * @param id The seasonal theme id (halloween, christmas).
     * @param enabled Whether the seasonal theme is now on.
     */
    fun logSeasonalFilter(
        id: String,
        enabled: Boolean,
    )

    /**
     * Logs toggling the lightsaber easter egg on movie or show details.
     * @param ignited Whether the lightsaber is now on.
     * @param mediaType The details media type (movie, show).
     */
    fun logLightsaber(
        ignited: Boolean,
        mediaType: String,
    )

    enum class CommentContent {
        Text,
        Gif,
        TextAndGif,
    }

    interface Trivia {
        /**
         * Logs a screen view event for trivia screens.
         */
        fun logScreenView(source: String)
    }

    interface Reactions {
        /**
         * Logs the addition of a reaction.
         */
        fun logReactionAdd(
            reaction: String,
            source: String,
        )

        /**
         * Logs the removal of a reaction.
         */
        fun logReactionRemove(source: String)

        /**
         * Logs the addition of a reaction to a movie, show, season or episode.
         */
        fun logMediaReactionAdd(
            reaction: String,
            mediaType: String,
            source: String? = null,
        )

        /**
         * Logs the removal of a reaction from a movie, show, season or episode.
         */
        fun logMediaReactionRemove(
            reaction: String,
            mediaType: String,
            source: String? = null,
        )
    }

    interface Ratings {
        /**
         * Logs the addition of a rating.
         */
        fun logRatingAdd(
            rating: Int,
            mediaType: String,
            source: String? = null,
        )

        /**
         * Logs the removal of a rating.
         */
        fun logRatingRemove(
            mediaType: String,
            source: String? = null,
        )

        /**
         * Logs replacing an existing rating with a new value.
         */
        fun logRatingChange(
            rating: Int,
            mediaType: String,
            source: String? = null,
        )

        /**
         * Logs the removal of a favorite media.
         */
        fun logFavoriteAdd(mediaType: String)

        /**
         * Logs the removal of a favorite media.
         */
        fun logFavoriteRemove(
            mediaType: String,
            source: String,
        )
    }

    interface Comments {
        /**
         * Logs the addition of a comment.
         */
        fun logCommentAdd(
            mediaType: String,
            content: CommentContent,
            hasUserTag: Boolean,
        )

        /**
         * Logs the removal of a comment.
         */
        fun logCommentRemove()

        /**
         * Logs the addition of a reply to a comment.
         */
        fun logReplyAdd(
            content: CommentContent,
            hasUserTag: Boolean,
        )

        /**
         * Logs editing an existing comment or reply.
         */
        fun logCommentEdit(
            content: CommentContent,
            hasUserTag: Boolean,
        )

        /**
         * Logs the removal of a reply to a comment.
         */
        fun logReplyRemove()

        /**
         * Logs a comment or reply being translated, on device or in Google Translate.
         * @param characters The number of characters sent for translation.
         */
        fun logCommentTranslate(characters: Int)

        /**
         * Logs the empty reviews banner being used to write the first review.
         */
        fun logFirstReviewCta()

        /**
         * Logs revealing a blurred spoiler comment.
         */
        fun logSpoilerReveal()

        /**
         * Logs a GIF picker interaction.
         * @param action The interaction (open, category, select).
         * @param source Where the picker was opened from (comment, review).
         */
        fun logGifPicker(
            action: String,
            source: String,
        )
    }

    interface Progress {
        /**
         * Logs adding media to watched history.
         */
        fun logAddWatchedMedia(
            mediaType: String,
            source: String,
            date: String?,
        )

        /**
         * Logs removing media from watched history.
         */
        fun logRemoveWatchedMedia(
            mediaType: String,
            source: String,
        )

        /**
         * Logs adding media to watchlist.
         */
        fun logAddWatchlistMedia(
            mediaType: String,
            source: String,
        )

        /**
         * Logs removing media from watchlist.
         */
        fun logRemoveWatchlistMedia(
            mediaType: String,
            source: String,
        )

        /**
         * Logs starting a check-in.
         * @param mediaType The checked-in media type (movie, episode).
         */
        fun logCheckInStart(mediaType: String)

        /**
         * Logs stopping an active check-in.
         * @param mediaType The checked-in media type (movie, episode).
         */
        fun logCheckInStop(mediaType: String)

        /**
         * Logs dropping a show or a movie in progress.
         * @param mediaType The dropped media type (show, movie).
         */
        fun logDrop(mediaType: String)

        /**
         * Logs hiding a recommended show or movie.
         * @param mediaType The hidden media type (show, movie).
         */
        fun logHideRecommendation(mediaType: String)
    }

    interface Lists {
        /**
         * Logs adding a media item to a personal list.
         */
        fun logListItemAdd()

        /**
         * Logs removing a media item from a personal list.
         */
        fun logListItemRemove()

        /**
         * Logs creating a personal list.
         */
        fun logListCreate()

        /**
         * Logs editing a personal list.
         */
        fun logListEdit()

        /**
         * Logs deleting a personal list.
         */
        fun logListDelete()

        /**
         * Logs liking or unliking a list.
         */
        fun logListLike(liked: Boolean)

        /**
         * Logs a list collaborator action.
         * @param action The action (add, remove, leave, limit-reached, view-moved).
         */
        fun logListCollaborator(action: String)

        /**
         * Logs creating a smart list.
         */
        fun logSmartListCreate()

        /**
         * Logs updating a smart list.
         */
        fun logSmartListUpdate()

        /**
         * Logs deleting a smart list.
         */
        fun logSmartListDelete()

        /**
         * Logs changing the sort of a list.
         * @param sortBy The sort field (default, added, title, ...).
         * @param sortHow The sort direction (asc, desc).
         */
        fun logListSort(
            sortBy: String,
            sortHow: String,
        )

        /**
         * Logs opening the list of people who shared a watchlist item.
         */
        fun logSharedByOpen()
    }

    interface Today {
        /**
         * Logs opening the Today stories viewer.
         * @param source Where the viewer was opened from (navbar, overview, link).
         * @param hasUnseen Whether any story was unseen when opened.
         */
        fun logOpen(
            source: String,
            hasUnseen: Boolean,
        )

        /**
         * Logs entering a story group.
         * @param type The group type (for-you, title).
         */
        fun logStory(type: String)

        /**
         * Logs closing the Today stories viewer.
         * @param reason Why it closed (close, end, leave).
         * @param durationMs How long the viewer was open.
         * @param frames Distinct frames shown.
         * @param groups Distinct groups shown.
         */
        fun logClose(
            reason: String,
            durationMs: Long,
            frames: Int,
            groups: Int,
        )

        /**
         * Logs an action taken on a story frame.
         * @param action The action (watchlist, mark-as-watched, view-all, details).
         * @param frame The frame type (for-you, summary, friend).
         */
        fun logAction(
            action: String,
            frame: String,
        )

        /**
         * Logs changing how the Today page groups activity.
         * @param grouping The grouping picked (time, title, person).
         */
        fun logGrouping(grouping: String)

        /**
         * Logs picking a day on the Today page.
         * @param day The day picked (today, yesterday, week).
         */
        fun logDay(day: String)
    }

    interface Mixtape {
        /**
         * Logs opening Mixtape.
         * @param source Where Mixtape was opened from (navbar, poster-menu).
         * @param type The media type (movie, show).
         */
        fun logOpen(
            source: String,
            type: String,
        )

        /**
         * Logs adding a pick.
         * @param source Where the pick was made (grid, search).
         * @param type The media type (movie, show).
         * @param picks Number of picks after this one.
         */
        fun logPick(
            source: String,
            type: String,
            picks: Int,
        )

        /**
         * Logs the picker running out of titles that fit every pick.
         * @param type The media type (movie, show).
         * @param picks Number of picks.
         */
        fun logNoFits(
            type: String,
            picks: Int,
        )

        /**
         * Logs starting a mix.
         * @param type The media type (movie, show).
         * @param picks Number of picks.
         * @param fits Number of fitting titles shown.
         */
        fun logMix(
            type: String,
            picks: Int,
            fits: Int,
        )

        /**
         * Logs an action on a result card.
         * @param action The action (open, skip, watchlist).
         * @param position 1-based position of the card in the round.
         * @param type The media type (movie, show).
         */
        fun logResult(
            action: String,
            position: Int,
            type: String,
        )
    }

    interface Playback {
        /**
         * Logs the start of Plex Play media playback.
         */
        fun logPlaybackStart(mediaType: String)

        /**
         * Logs the end of Plex Play media playback.
         */
        fun logPlaybackStop(mediaType: String)

        /**
         * Logs playing a movie or show trailer.
         * @param slug The movie or show slug.
         */
        fun logTrailer(slug: String)

        /**
         * Logs playing an extra video.
         * @param slug The movie or show slug.
         * @param type The video type (trailer, teaser, clip, ...).
         */
        fun logExtras(
            slug: String,
            type: String,
        )

        /**
         * Logs playing a soundtrack track.
         * @param source The list the track was played from (soundtrack-summary, soundtrack-screen).
         * @param position The track position in the soundtrack.
         * @param matchedOn How the track was matched to Spotify, or "unknown".
         */
        fun logSoundtrack(
            source: String,
            position: Int,
            matchedOn: String,
        )

        /**
         * Logs opening a streaming service from where to watch.
         * @param source The streaming service source slug.
         */
        fun logStreamOn(source: String)
    }

    interface Vip {
        /**
         * Logs a VIP upsell that stayed fully visible for one second.
         * @param source The upsell entry point.
         */
        fun logUpsellImpression(source: String)

        /**
         * Logs opening the VIP paywall.
         * @param source The upsell that opened it.
         * @param flow The purchase kind (new, renew, switch).
         */
        fun logView(
            source: String,
            flow: String,
        )

        /**
         * Logs the user cancelling the store purchase sheet.
         */
        fun logCheckoutCanceled(
            plan: String,
            source: String,
            flow: String,
        )

        /**
         * Logs a purchase that failed before verification.
         * @param error A short error code, never a message.
         */
        fun logCheckoutFailed(
            plan: String,
            source: String,
            flow: String,
            error: String,
        )

        /**
         * Logs a purchase verified by the Trakt API.
         */
        fun logConfirmed(
            plan: String,
            source: String,
            flow: String,
        )

        /**
         * Logs a purchase the Trakt API failed to verify.
         * @param error A short error code, never a message.
         */
        fun logConfirmFailed(
            plan: String,
            source: String,
            flow: String,
            error: String,
        )
    }
}
