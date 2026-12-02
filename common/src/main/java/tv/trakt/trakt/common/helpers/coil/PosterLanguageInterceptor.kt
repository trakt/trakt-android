package tv.trakt.trakt.common.helpers.coil

import androidx.appcompat.app.AppCompatDelegate
import coil3.ImageLoader
import coil3.disk.DiskCache
import coil3.intercept.Interceptor
import coil3.memory.MemoryCache
import coil3.request.ImageResult
import coil3.request.SuccessResult
import io.ktor.client.plugins.ClientRequestException
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import tv.trakt.trakt.common.data.local.PosterLanguagesLocalSource
import tv.trakt.trakt.common.data.remote.MediaImagesRemoteSource
import tv.trakt.trakt.common.helpers.extensions.nowUtcInstant
import tv.trakt.trakt.common.helpers.extensions.rethrowCancellation
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

private val posterPattern =
    Regex("""^(https://media\.trakt\.tv/(movies|shows)/(\d+)/[a-z]+)/poster\.webp$""")

internal data class LocalizedPoster(
    val url: String,
    val type: String,
    val id: String,
    val language: String,
)

internal fun toPosterLanguage(locale: Locale): String? {
    val language = locale.toLanguageTag().substringBefore('-').lowercase()
    if (language.isBlank() || language == "en" || language == "und") return null

    return language
}

internal fun toLocalizedPoster(
    url: String,
    language: String,
): LocalizedPoster? {
    val match = posterPattern.matchEntire(url) ?: return null
    val (base, type, id) = match.destructured

    return LocalizedPoster(
        url = "$base/poster-$language.webp",
        type = type,
        id = id,
        language = language,
    )
}

private fun appPosterLanguage(): String? {
    val locale = AppCompatDelegate.getApplicationLocales().get(0) ?: Locale.getDefault()
    return toPosterLanguage(locale)
}

/**
 * Memory cache key for a poster used as a placeholder. Coil reads placeholders before
 * interceptors run, so the key must already point at the localized poster when one is cached.
 */
fun ImageLoader.posterPlaceholderKey(url: String?): String? {
    if (url == null) return null
    val language = appPosterLanguage() ?: return url
    val localizedUrl = toLocalizedPoster(url, language)?.url ?: return url
    if (memoryCache?.get(MemoryCache.Key(localizedUrl)) == null) return url

    return localizedUrl
}

internal class PosterLanguageInterceptor(
    private val remoteSource: MediaImagesRemoteSource,
    private val localSource: PosterLanguagesLocalSource,
    private val diskCache: () -> DiskCache?,
) : Interceptor {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val manifests = ConcurrentHashMap<String, Deferred<Set<String>>>()

    override suspend fun intercept(chain: Interceptor.Chain): ImageResult {
        val url = chain.request.data as? String ?: return chain.proceed()
        val language = appPosterLanguage() ?: return chain.proceed()
        val poster = toLocalizedPoster(url, language) ?: return chain.proceed()

        if (!isCachedOnDisk(poster) && !hasPosterLanguage(poster)) {
            return chain.proceed()
        }

        val request = chain.request.newBuilder().data(poster.url).build()
        val result = chain.withRequest(request).proceed()

        if (result is SuccessResult) {
            return result
        }

        return chain.proceed()
    }

    // A localized poster on disk proves the manifest listed it, so a cold start or an offline
    // session skips the manifest lookup. Once the manifest is known, it answers instead.
    private suspend fun isCachedOnDisk(poster: LocalizedPoster): Boolean {
        if (manifests.containsKey(manifestKey(poster))) return false
        val cache = diskCache() ?: return false

        return withContext(Dispatchers.IO) {
            cache.openSnapshot(poster.url)?.use { true } ?: false
        }
    }

    private fun manifestKey(poster: LocalizedPoster): String {
        return "${poster.type}/${poster.id}"
    }

    private suspend fun hasPosterLanguage(poster: LocalizedPoster): Boolean {
        val key = manifestKey(poster)
        val manifest = manifests.computeIfAbsent(key) {
            scope.async { loadPosterLanguages(key, poster) }
        }

        return try {
            manifest.await().contains(poster.language)
        } catch (error: Exception) {
            error.rethrowCancellation {
                manifests.remove(key, manifest)
            }
            false
        }
    }

    private suspend fun loadPosterLanguages(
        key: String,
        poster: LocalizedPoster,
    ): Set<String> {
        val now = nowUtcInstant()
        localSource.getLanguages(key, now)?.let { return it }

        return fetchPosterLanguages(poster.type, poster.id).also {
            localSource.putLanguages(key, it, now)
        }
    }

    // A missing (404) or unreadable manifest means "no localized posters" and is stored. Other
    // failures throw, so the lookup is retried on the next load.
    private suspend fun fetchPosterLanguages(
        type: String,
        id: String,
    ): Set<String> {
        return try {
            remoteSource
                .getImageManifest(type = type, id = id)
                .poster
                ?.langs
                .orEmpty()
                .toSet()
        } catch (error: ClientRequestException) {
            if (error.response.status != HttpStatusCode.NotFound) throw error
            emptySet()
        } catch (_: SerializationException) {
            emptySet()
        }
    }
}
