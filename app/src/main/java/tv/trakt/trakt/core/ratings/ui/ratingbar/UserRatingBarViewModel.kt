package tv.trakt.trakt.core.ratings.ui.ratingbar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import tv.trakt.trakt.common.core.tutorials.TutorialsManager
import tv.trakt.trakt.common.core.tutorials.model.TutorialKey

@Suppress("UNCHECKED_CAST")
internal class UserRatingBarViewModel(
    private val tutorialsManager: TutorialsManager,
) : ViewModel() {
    private val initialState = UserRatingBarState()

    private val tutorialDoneState = MutableStateFlow(initialState.tutorialDone)

    init {
        loadTutorial()
    }

    private fun loadTutorial() {
        viewModelScope.launch {
            val done = tutorialsManager.get(TutorialKey.RatingBarSwipe)
            tutorialDoneState.update { done }
        }
    }

    fun acknowledgeTutorial() {
        if (tutorialDoneState.value) {
            return
        }
        tutorialDoneState.update { true }
        viewModelScope.launch {
            tutorialsManager.acknowledge(TutorialKey.RatingBarSwipe)
        }
    }

    val state = combine(
        tutorialDoneState,
    ) { state ->
        UserRatingBarState(
            tutorialDone = state[0] as Boolean,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = initialState,
    )
}
