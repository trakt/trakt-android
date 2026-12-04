package tv.trakt.trakt.core.summary.social

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import tv.trakt.trakt.core.summary.social.model.MediaSocialActivity

@Suppress("UNCHECKED_CAST", "USELESS_CAST")
internal class MediaSocialActivityViewModel(
    activity: ImmutableList<MediaSocialActivity>,
) : ViewModel() {
    private val initialState = MediaSocialActivityState(activity = activity)

    private val activityState = MutableStateFlow(initialState.activity)

    val state = combine(
        activityState,
    ) { state ->
        MediaSocialActivityState(
            activity = state[0] as ImmutableList<MediaSocialActivity>?,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = initialState,
    )
}
