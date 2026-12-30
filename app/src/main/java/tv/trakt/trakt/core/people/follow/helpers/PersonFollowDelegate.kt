package tv.trakt.trakt.core.people.follow.helpers

import kotlinx.collections.immutable.ImmutableSet
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import tv.trakt.trakt.common.model.Person
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.core.people.follow.model.FollowPersonMessage
import tv.trakt.trakt.core.people.follow.usecases.FollowPersonUseCase
import tv.trakt.trakt.core.people.follow.usecases.FollowPersonUseCase.Result

internal class PersonFollowDelegate(
    private val followPersonUseCase: FollowPersonUseCase,
    private val scope: CoroutineScope,
    private val source: String,
) {
    val followedIds: Flow<ImmutableSet<TraktId>> = followPersonUseCase.observeFollowedIds()
    val pendingIds: Flow<ImmutableSet<TraktId>> = followPersonUseCase.observePendingIds()

    val messages: Flow<FollowPersonMessage>
        field = MutableSharedFlow<FollowPersonMessage>(replay = 0)

    fun isPending(personId: TraktId): Boolean {
        return followPersonUseCase.isPending(personId)
    }

    fun setFollowed(
        person: Person,
        followed: Boolean,
    ) {
        if (isPending(person.ids.trakt)) {
            return
        }

        scope.launch {
            val result = followPersonUseCase.setFollowed(
                person = person,
                followed = followed,
                source = source,
            )
            when (result) {
                Result.Saved -> {
                    messages.emit(
                        when {
                            followed -> FollowPersonMessage.Followed(person.name)
                            else -> FollowPersonMessage.Unfollowed(person.name)
                        },
                    )
                }
                Result.Replaced -> {
                    Unit
                }
                Result.LimitReached -> {
                    messages.emit(FollowPersonMessage.LimitReached(person.name))
                }
                Result.Failed -> {
                    messages.emit(FollowPersonMessage.FollowFailed(person.name))
                }
            }
        }
    }

    suspend fun show(message: FollowPersonMessage) {
        messages.emit(message)
    }
}
