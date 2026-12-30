package tv.trakt.trakt.common.data.local

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import tv.trakt.trakt.common.model.TraktId
import tv.trakt.trakt.common.model.people.FollowedPerson
import tv.trakt.trakt.common.model.people.FollowedPersonTitle

class FollowedPeopleLocalSource {
    private val storage = MutableStateFlow<List<FollowedPerson>?>(null)

    @Volatile
    var titles: List<FollowedPersonTitle>? = null
        private set

    /**
     * Changes on every [clear], so work started before signing out can be told apart.
     */
    @Volatile
    var session: Int = 0
        private set

    val people: StateFlow<List<FollowedPerson>?> = storage.asStateFlow()

    /**
     * Whether [people] came from the server. A tap before the first load leaves only that person in it.
     */
    @Volatile
    var isLoaded: Boolean = false
        private set

    /**
     * Skips the write when [session] has ended, or when the list changed after [previous] was read,
     * so a tap made during a reload is not lost.
     *
     * @return whether the list was written.
     */
    @Synchronized
    fun replace(
        session: Int,
        previous: List<FollowedPerson>?,
        people: List<FollowedPerson>,
    ): Boolean {
        if (session != this.session) {
            return false
        }

        // Set before the list changes, because observers read it as soon as they get the new list.
        val wasLoaded = isLoaded
        isLoaded = true
        val isWritten = storage.compareAndSet(previous, people)
        if (!isWritten) {
            isLoaded = wasLoaded
        }
        return isWritten
    }

    @Synchronized
    fun replaceTitles(
        session: Int,
        titles: List<FollowedPersonTitle>,
    ) {
        if (session != this.session) return
        this.titles = titles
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
        session++
        isLoaded = false
        storage.value = null
        titles = null
    }
}
