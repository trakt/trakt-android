package tv.trakt.trakt.common.data.local

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.people.FollowedPerson

class FollowedPeopleLocalSource {
    private val storage = MutableStateFlow<List<FollowedPerson>?>(null)

    val people: StateFlow<List<FollowedPerson>?> = storage.asStateFlow()

    /**
     * Changes when the account signs out, so an answer for the old account can be told apart.
     */
    @Volatile
    var session = Any()
        private set

    /**
     * False while the list only has taps made before the first load finished.
     */
    @Volatile
    var isLoaded = false
        private set

    /**
     * Skips the write when the account signed out, or when the list changed after [previous]
     * was read, so a tap made during a reload is not lost.
     */
    @Synchronized
    fun replace(
        session: Any,
        previous: List<FollowedPerson>?,
        people: List<FollowedPerson>,
    ) {
        if (session === this.session && storage.compareAndSet(previous, people)) {
            isLoaded = true
        }
    }

    fun add(person: FollowedPerson) {
        storage.update { people ->
            listOf(person) + people.orEmpty().filterNot { it.id == person.id }
        }
    }

    fun remove(personId: TraktId) {
        storage.update { people ->
            people?.filterNot { it.id == personId }
        }
    }

    fun contains(personId: TraktId): Boolean {
        return storage.value.orEmpty().any { it.id == personId }
    }

    @Synchronized
    fun clear() {
        session = Any()
        isLoaded = false
        storage.value = null
    }
}
