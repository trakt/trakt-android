package tv.trakt.trakt.core.gettingstarted.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import tv.trakt.trakt.common.model.GettingStartedStep
import tv.trakt.trakt.common.model.GettingStartedStep.Account
import tv.trakt.trakt.common.model.GettingStartedStep.Follow
import tv.trakt.trakt.common.model.GettingStartedStep.Rate
import tv.trakt.trakt.common.model.GettingStartedStep.Watched
import tv.trakt.trakt.common.model.GettingStartedStep.Watchlist
import tv.trakt.trakt.resources.R

@get:StringRes
internal val GettingStartedStep.title: Int
    get() = when (this) {
        Account -> R.string.onboarding_step_account_title
        Watchlist -> R.string.onboarding_step_watchlist_title
        Watched -> R.string.onboarding_step_watched_title
        Rate -> R.string.onboarding_step_rate_title
        Follow -> R.string.onboarding_step_follow_title
    }

@get:StringRes
internal val GettingStartedStep.hint: Int?
    get() = when (this) {
        Account -> null
        Watchlist -> R.string.onboarding_step_watchlist_hint
        Watched -> R.string.onboarding_step_watched_hint
        Rate -> R.string.onboarding_step_rate_hint
        Follow -> R.string.onboarding_step_follow_hint
    }

@get:StringRes
internal val GettingStartedStep.cta: Int?
    get() = when (this) {
        Account -> null
        Watchlist -> R.string.onboarding_step_watchlist_cta
        Watched -> R.string.onboarding_step_watched_cta
        Rate -> R.string.onboarding_step_rate_cta
        Follow -> R.string.onboarding_step_follow_share_cta
    }

@get:StringRes
internal val GettingStartedStep.objective: Int?
    get() = when (this) {
        Account -> null
        Watchlist -> R.string.onboarding_step_watchlist_objective
        Watched -> R.string.onboarding_step_watched_objective
        Rate -> R.string.onboarding_step_rate_objective
        Follow -> R.string.onboarding_step_follow_objective
    }

@get:DrawableRes
internal val GettingStartedStep.icon: Int
    get() = when (this) {
        Account -> R.drawable.ic_check
        Watchlist -> R.drawable.ic_bookmark_off
        Watched -> R.drawable.ic_eye
        Rate -> R.drawable.ic_star_trakt_on
        Follow -> R.drawable.ic_following
    }
