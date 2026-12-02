package tv.trakt.trakt.app.core.main

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import tv.trakt.trakt.common.auth.session.SessionManager
import tv.trakt.trakt.common.core.user.usecases.LoadUserProfileUseCase
import tv.trakt.trakt.common.core.user.usecases.lists.LoadUserFavoritesUseCase
import tv.trakt.trakt.common.core.user.usecases.progress.LoadUserProgressUseCase
import tv.trakt.trakt.common.core.user.usecases.ratings.LoadUserRatingsUseCase
import tv.trakt.trakt.common.firebase.analytics.Analytics
import tv.trakt.trakt.common.helpers.extensions.nowUtcInstant
import tv.trakt.trakt.common.helpers.extensions.recordError
import tv.trakt.trakt.common.helpers.extensions.rethrowCancellation
import tv.trakt.trakt.common.model.User
import java.time.Instant
import java.time.temporal.ChronoUnit.MINUTES

private val KEY_SHOW_SPLASH = booleanPreferencesKey("key_show_splash")

@Suppress("UNCHECKED_CAST")
internal class MainViewModel(
    private val sessionManager: SessionManager,
    private val mainDataStore: DataStore<Preferences>,
    private val loadUserProfileUseCase: LoadUserProfileUseCase,
    private val loadUserProgressUseCase: LoadUserProgressUseCase,
    private val loadUserRatingsUseCase: LoadUserRatingsUseCase,
    private val loadUserFavoritesUseCase: LoadUserFavoritesUseCase,
    private val analytics: Analytics,
) : ViewModel() {
    private val initialState = MainState()

    private val splashState = MutableStateFlow(initialState.splash)
    private val profileState = MutableStateFlow(initialState.profile)
    private val signedOutState = MutableStateFlow(initialState.isSignedOut)

    private var lastLoadTime: Instant? = null

    init {
        observeProfile()
        loadProfile()
        loadSplashScreen()
    }

    private fun loadSplashScreen() {
        viewModelScope.launch {
            val data = mainDataStore.data.first()

            val splashShown = data[KEY_SHOW_SPLASH] ?: false
            mainDataStore.edit {
                it[KEY_SHOW_SPLASH] = true
            }

            splashState.update { !splashShown }
        }
    }

    private fun observeProfile() {
        viewModelScope.launch {
            sessionManager.observeProfile()
                .collect { profile ->
                    val isSignedOut = profile == null && profileState.value != null
                    profileState.update { profile }
                    signedOutState.update { isSignedOut }
                }
        }
    }

    private fun loadProfile() {
        viewModelScope.launch {
            try {
                val user = loadUserProfileUseCase.loadUserProfile()
                user?.let {
                    analytics.setUserId(user.ids.trakt.value.toString())
                    analytics.setUserProperty("vip", user.isAnyVip.toString().lowercase())
                    analytics.setUserProperty("director", user.isDirector.toString().lowercase())
                }
            } catch (error: Exception) {
                error.rethrowCancellation()
                Timber.e(error, "Failed to load user profile")
            }
        }
    }

    fun loadData() {
        if (lastLoadTime != null && nowUtcInstant().minus(1, MINUTES) < lastLoadTime) {
            Timber.d("loadData(): skipping load, last load was less than 1 minute ago")
            return
        }

        viewModelScope.launch {
            try {
                if (!sessionManager.isAuthenticated()) {
                    return@launch
                }

                coroutineScope {
                    launch { refreshIsolated { loadUserProgressUseCase.loadProgress() } }
                    launch { refreshIsolated { loadUserRatingsUseCase.loadAll() } }
                    launch { refreshIsolated { loadUserFavoritesUseCase.loadAll() } }
                }
            } catch (error: Exception) {
                error.rethrowCancellation {
                    Timber.recordError(error)
                }
            } finally {
                lastLoadTime = nowUtcInstant()
            }
        }
    }

    private suspend fun refreshIsolated(block: suspend () -> Unit) {
        try {
            block()
        } catch (error: Exception) {
            error.rethrowCancellation {
                Timber.recordError(error)
            }
        }
    }

    fun dismissSplash() {
        splashState.update { false }
        Timber.d("Splash screen dismissed")
    }

    val state = combine(
        splashState,
        profileState,
        signedOutState,
    ) { state ->
        MainState(
            splash = state[0] as Boolean?,
            profile = state[1] as User?,
            isSignedOut = state[2] as Boolean?,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = initialState,
    )
}
