package tv.trakt.trakt.core.applinks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import tv.trakt.trakt.common.helpers.LoadingState.Done
import tv.trakt.trakt.common.helpers.LoadingState.Idle
import tv.trakt.trakt.common.helpers.LoadingState.Loading
import tv.trakt.trakt.common.helpers.extensions.getHttpCode
import tv.trakt.trakt.common.helpers.extensions.recordError
import tv.trakt.trakt.common.helpers.extensions.rethrowCancellation
import tv.trakt.trakt.common.model.Comment
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.core.applinks.model.AppLink
import tv.trakt.trakt.core.applinks.usecases.GetLinkedCommentUseCase
import tv.trakt.trakt.core.applinks.usecases.GetLinkedListUseCase
import tv.trakt.trakt.core.applinks.usecases.RecordShareArrivalUseCase
import tv.trakt.trakt.core.applinks.usecases.ResolveImdbLinkUseCase
import tv.trakt.trakt.core.people.usecases.GetPersonUseCase
import tv.trakt.trakt.core.summary.movies.usecases.GetMovieDetailsUseCase
import tv.trakt.trakt.core.summary.shows.usecases.GetShowDetailsUseCase
import tv.trakt.trakt.core.userprofile.usecases.GetUserProfileDetailsUseCase
import java.net.HttpURLConnection.HTTP_NOT_FOUND

internal class AppLinkViewModel(
    private val getShowDetailsUseCase: GetShowDetailsUseCase,
    private val getMovieDetailsUseCase: GetMovieDetailsUseCase,
    private val getPersonUseCase: GetPersonUseCase,
    private val getLinkedCommentUseCase: GetLinkedCommentUseCase,
    private val getLinkedListUseCase: GetLinkedListUseCase,
    private val getUserProfileUseCase: GetUserProfileDetailsUseCase,
    private val resolveImdbLinkUseCase: ResolveImdbLinkUseCase,
    private val recordShareArrivalUseCase: RecordShareArrivalUseCase,
) : ViewModel() {
    private val initialState = AppLinkState()

    private val loadingState = MutableStateFlow(initialState.loading)

    private var openJob: Job? = null

    private suspend fun getLinkedComment(commentId: TraktId?): Comment? {
        if (commentId == null) return null

        return try {
            getLinkedCommentUseCase.getComment(commentId)
        } catch (error: Exception) {
            error.rethrowCancellation {
                if (error.getHttpCode() != HTTP_NOT_FOUND) {
                    Timber.recordError(error)
                }
            }
            null
        }
    }

    fun openAppLink(link: AppLink) {
        openJob?.cancel()
        openJob = viewModelScope.launch {
            try {
                loadingState.update { Loading }

                // Links carry slugs or IMDb IDs, while details destinations expect Trakt IDs.
                val event = when (link) {
                    is AppLink.Show -> {
                        coroutineScope {
                            val comment = async { getLinkedComment(link.commentId) }
                            AppLinkEvent.OpenShow(
                                showId = getShowDetailsUseCase.getShow(link.slug).ids.trakt,
                                comment = comment.await(),
                            )
                        }
                    }
                    is AppLink.Movie -> {
                        coroutineScope {
                            val comment = async { getLinkedComment(link.commentId) }
                            AppLinkEvent.OpenMovie(
                                movieId = getMovieDetailsUseCase.getMovie(link.slug).ids.trakt,
                                comment = comment.await(),
                            )
                        }
                    }
                    is AppLink.Person -> {
                        AppLinkEvent.OpenPerson(
                            personId = getPersonUseCase.getPersonDetails(link.slug).ids.trakt,
                        )
                    }
                    is AppLink.Comment -> {
                        AppLinkEvent.OpenComment(
                            comment = getLinkedCommentUseCase.getComment(link.id),
                        )
                    }
                    is AppLink.Imdb -> {
                        resolveImdbLinkUseCase.resolve(link.imdbId)
                    }
                    is AppLink.User -> {
                        AppLinkEvent.OpenUser(
                            user = getUserProfileUseCase.getUserProfileDetails(link.id),
                        )
                    }
                    is AppLink.UserList -> {
                        AppLinkEvent.OpenList(
                            list = getLinkedListUseCase.getList(link.id),
                        )
                    }
                }
                loadingState.update { Done }
                events.emit(event)
            } catch (error: Exception) {
                error.rethrowCancellation {
                    if (error.getHttpCode() != HTTP_NOT_FOUND) {
                        Timber.recordError(error)
                    }
                }
                loadingState.update { Done }
                events.emit(AppLinkEvent.Error)
            }
        }

        viewModelScope.launch {
            recordShareArrivalUseCase.record(link)
        }
    }

    fun cancelAppLink() {
        openJob?.cancel()
        loadingState.update { Idle }
    }

    val state = combine(
        loadingState,
    ) { state ->
        AppLinkState(
            loading = state[0],
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = initialState,
    )

    val events: Flow<AppLinkEvent>
        field = MutableSharedFlow<AppLinkEvent>(replay = 0)
}
