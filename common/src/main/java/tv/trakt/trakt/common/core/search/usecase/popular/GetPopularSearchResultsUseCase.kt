package tv.trakt.trakt.common.core.search.usecase.popular

import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import tv.trakt.trakt.common.core.search.SearchState.SearchResult
import tv.trakt.trakt.common.core.search.model.SearchFilter
import tv.trakt.trakt.common.core.search.model.SearchFilter.Lists
import tv.trakt.trakt.common.core.search.model.SearchFilter.Media
import tv.trakt.trakt.common.core.search.model.SearchFilter.Movies
import tv.trakt.trakt.common.core.search.model.SearchFilter.People
import tv.trakt.trakt.common.core.search.model.SearchFilter.Shows
import tv.trakt.trakt.common.core.search.model.SearchItem
import tv.trakt.trakt.common.core.search.usecase.GetBirthdayPeopleUseCase
import tv.trakt.trakt.common.helpers.extensions.asyncMap
import tv.trakt.trakt.common.helpers.extensions.nowUtc
import tv.trakt.trakt.common.model.Person
import tv.trakt.trakt.common.model.TraktId

internal class GetPopularSearchResultsUseCase(
    private val getPopularSearchesUseCase: GetPopularSearchUseCase,
    private val getBirthdayPeopleUseCase: GetBirthdayPeopleUseCase,
) {
    suspend fun getLocalResults(
        filter: SearchFilter,
        isListLiked: (TraktId) -> Boolean,
    ): SearchResult {
        return coroutineScope {
            val showsAsync = async {
                getPopularSearchesUseCase.getLocalShows()
            }
            val moviesAsync = async {
                getPopularSearchesUseCase.getLocalMovies()
            }
            val peopleAsync = async {
                var localPeople = getBirthdayPeopleUseCase.getLocalPeople()
                if (localPeople.firstOrNull()?.birthday?.monthValue != nowUtc().monthValue) {
                    // If the month of the first person's birthday is not the current month, local data is outdated.
                    // Clear it to fetch fresh.
                    localPeople = emptyList<Person>().toImmutableList()
                }
                localPeople
            }
            val listsAsync = async {
                getPopularSearchesUseCase.getLocalLists()
            }

            val shows = when (filter) {
                in arrayOf(Media, Shows) -> showsAsync.await()
                else -> emptyList()
            }
            val movies = when (filter) {
                in arrayOf(Media, Movies) -> moviesAsync.await()
                else -> emptyList()
            }
            val people = when (filter) {
                in arrayOf(People) -> peopleAsync.await()
                else -> emptyList()
            }
            val lists = when (filter) {
                in arrayOf(Lists) -> listsAsync.await()
                else -> emptyList()
            }

            when (filter) {
                Lists -> {
                    SearchResult(
                        items = lists
                            .asyncMap {
                                SearchItem.List(
                                    list = it.list,
                                    liked = isListLiked(it.list.ids.trakt),
                                )
                            }
                            .toImmutableList(),
                    )
                }

                People -> {
                    SearchResult(
                        items = people
                            .asyncMap {
                                SearchItem.Person(
                                    rank = 0,
                                    person = it,
                                    showBirthday = true,
                                )
                            }
                            .toImmutableList(),
                    )
                }

                else -> {
                    SearchResult(
                        items = buildList {
                            val showItems = shows.asyncMap {
                                SearchItem.Show(
                                    rank = it.rank.toLong(),
                                    show = it.show,
                                )
                            }
                            val movieItems = movies.asyncMap {
                                SearchItem.Movie(
                                    rank = it.rank.toLong(),
                                    movie = it.movie,
                                )
                            }
                            addAll(showItems)
                            addAll(movieItems)
                        }
                            .sortedByDescending { it.rank }
                            .toImmutableList(),
                    )
                }
            }
        }
    }

    suspend fun getResults(
        filter: SearchFilter,
        isListLiked: (TraktId) -> Boolean,
    ): SearchResult {
        return coroutineScope {
            val showsAsync = async {
                if (getPopularSearchesUseCase.isLocalShowsValid()) {
                    getPopularSearchesUseCase.getLocalShows()
                } else {
                    getPopularSearchesUseCase.getShows()
                }
            }
            val moviesAsync = async {
                if (getPopularSearchesUseCase.isLocalMoviesValid()) {
                    getPopularSearchesUseCase.getLocalMovies()
                } else {
                    getPopularSearchesUseCase.getMovies()
                }
            }
            val peopleAsync = async {
                if (getBirthdayPeopleUseCase.isLocalPeopleValid()) {
                    getBirthdayPeopleUseCase.getLocalPeople()
                } else {
                    getBirthdayPeopleUseCase.getPeople()
                }
            }
            val listsAsync = async {
                if (getPopularSearchesUseCase.isLocalListsValid()) {
                    getPopularSearchesUseCase.getLocalLists()
                } else {
                    getPopularSearchesUseCase.getLists()
                }
            }

            val shows = when (filter) {
                in arrayOf(Media, Shows) -> showsAsync.await()
                else -> emptyList()
            }
            val movies = when (filter) {
                in arrayOf(Media, Movies) -> moviesAsync.await()
                else -> emptyList()
            }
            val people = when (filter) {
                in arrayOf(People) -> peopleAsync.await()
                else -> emptyList()
            }
            val lists = when (filter) {
                in arrayOf(Lists) -> listsAsync.await()
                else -> emptyList()
            }

            when (filter) {
                Lists -> {
                    SearchResult(
                        items = lists
                            .asyncMap {
                                SearchItem.List(
                                    list = it.list,
                                    liked = isListLiked(it.list.ids.trakt),
                                )
                            }
                            .toImmutableList(),
                    )
                }
                People -> {
                    SearchResult(
                        items = people
                            .asyncMap {
                                SearchItem.Person(
                                    rank = 0,
                                    person = it,
                                    showBirthday = true,
                                )
                            }
                            .toImmutableList(),
                    )
                }
                else -> {
                    SearchResult(
                        items = buildList {
                            val showItems = shows.asyncMap {
                                SearchItem.Show(
                                    rank = it.rank.toLong(),
                                    show = it.show,
                                )
                            }
                            val movieItems = movies.asyncMap {
                                SearchItem.Movie(
                                    rank = it.rank.toLong(),
                                    movie = it.movie,
                                )
                            }
                            addAll(showItems)
                            addAll(movieItems)
                        }
                            .sortedByDescending { it.rank }
                            .toImmutableList(),
                    )
                }
            }
        }
    }
}
