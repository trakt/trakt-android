package tv.trakt.trakt.common.core.streamings.usecase

import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import tv.trakt.trakt.common.Config.DEFAULT_COUNTRY_CODE
import tv.trakt.trakt.common.core.streamings.data.local.cacheSourcesIfNeeded
import tv.trakt.trakt.common.core.streamings.helpers.popularCountriesComparator
import tv.trakt.trakt.common.core.streamings.helpers.popularServicesComparator
import tv.trakt.trakt.common.core.streamings.helpers.toStreamingService
import tv.trakt.trakt.common.core.streamings.model.AllStreamingsSection
import tv.trakt.trakt.common.core.streamings.model.StreamingServiceRow
import tv.trakt.trakt.common.core.streamings.model.StreamingsRequest
import tv.trakt.trakt.common.data.local.StreamingLocalSource
import tv.trakt.trakt.common.data.remote.StreamingRemoteSource
import tv.trakt.trakt.common.model.User
import tv.trakt.trakt.common.model.streamings.StreamingService
import tv.trakt.trakt.common.model.streamings.StreamingSource
import tv.trakt.trakt.common.model.streamings.StreamingType
import tv.trakt.trakt.common.model.streamings.StreamingType.Favorite
import tv.trakt.trakt.common.model.streamings.StreamingType.Free
import tv.trakt.trakt.common.model.streamings.StreamingType.Purchase
import tv.trakt.trakt.common.model.streamings.StreamingType.Rent
import tv.trakt.trakt.common.model.streamings.StreamingType.Subscription
import tv.trakt.trakt.common.networking.StreamingDto

/**
 * Every way to watch a media in every country it streams in, grouped by streaming type and
 * then by source. Sections arrive ordered by [StreamingType.order] with empty ones dropped.
 */
class GetAllStreamingsUseCase(
    private val remoteStreamingSource: StreamingRemoteSource,
    private val localStreamingSource: StreamingLocalSource,
) {
    suspend fun getStreamings(
        user: User,
        request: StreamingsRequest,
    ): ImmutableList<AllStreamingsSection> {
        localStreamingSource.cacheSourcesIfNeeded(remoteStreamingSource)

        // Ex. input favorite source: "pl-hbo_max", "us-netflix"
        val favoriteSources = user.streamings?.favorites
            ?.map { it.substringBefore("-") to it.substringAfter("-") }
            ?.toSet()
            .orEmpty()

        val sources = localStreamingSource.getAllStreamingSources()
        val streamings = remoteStreamingSource.getStreamings(
            request.copy(countryCode = null),
        )

        return groupStreamings(
            streamings = streamings,
            sources = sources,
            favoriteSources = favoriteSources,
            userCountry = user.streamings?.country ?: DEFAULT_COUNTRY_CODE,
        )
    }

    private fun groupStreamings(
        streamings: Map<String, StreamingDto>,
        sources: Map<String, StreamingSource>,
        favoriteSources: Set<Pair<String, String>>,
        userCountry: String,
    ): ImmutableList<AllStreamingsSection> {
        val resultMap = mapOf(
            Favorite to mutableListOf<StreamingService>(),
            Subscription to mutableListOf(),
            Purchase to mutableListOf(),
            Rent to mutableListOf(),
            Free to mutableListOf(),
        )

        val favorite = resultMap.getValue(Favorite)
        val subscriptions = resultMap.getValue(Subscription)
        val free = resultMap.getValue(Free)
        val purchase = resultMap.getValue(Purchase)
        val rent = resultMap.getValue(Rent)

        streamings.forEach { (country, streaming) ->
            subscriptions.addAll(
                streaming.subscription.mapNotNull { subscription ->
                    val source = sources[subscription.source] ?: return@mapNotNull null
                    if (subscription.linkDirect.isNullOrBlank()) {
                        return@mapNotNull null
                    }

                    subscription
                        .toStreamingService(
                            country = country,
                            source = source,
                        ).also { service ->
                            favoriteSources.firstOrNull {
                                it.first == country && it.second == subscription.source
                            }?.let {
                                favorite.add(service)
                            }
                        }
                },
            )

            free.addAll(
                streaming.free.mapNotNull { freeService ->
                    val source = sources[freeService.source] ?: return@mapNotNull null
                    if (freeService.linkDirect.isNullOrBlank()) {
                        return@mapNotNull null
                    }

                    freeService.toStreamingService(
                        country = country,
                        source = source,
                    ).also { service ->
                        favoriteSources.firstOrNull {
                            it.first == country && it.second == freeService.source
                        }?.let {
                            favorite.add(service)
                        }
                    }
                },
            )

            streaming.purchase.forEach {
                val source = sources[it.source] ?: return@forEach
                if (it.linkDirect.isNullOrBlank()) {
                    return@forEach
                }

                val service = it.toStreamingService(
                    country = country,
                    source = source,
                )

                if (!it.prices.purchase.isNullOrBlank()) {
                    purchase.add(service)
                }

                if (!it.prices.rent.isNullOrBlank()) {
                    rent.add(service)
                }

                favoriteSources.firstOrNull { source ->
                    source.first == country && source.second == service.source
                }?.let {
                    favorite.add(service)
                }
            }
        }

        val servicesComparator = popularServicesComparator()
        val countriesComparator = popularCountriesComparator(userCountry)

        return StreamingType.entries
            .sortedBy { it.order }
            .mapNotNull { type ->
                val rows = resultMap
                    .getValue(type)
                    .sortedWith(servicesComparator)
                    .groupBy { it.source }
                    .map { (source, rowServices) ->
                        StreamingServiceRow(
                            source = source,
                            services = rowServices
                                .distinctBy { it.country }
                                .sortedWith(countriesComparator)
                                .toImmutableList(),
                        )
                    }

                when {
                    rows.isEmpty() -> {
                        null
                    }
                    else -> {
                        AllStreamingsSection(
                            type = type,
                            rows = rows.toImmutableList(),
                        )
                    }
                }
            }
            .toImmutableList()
    }
}
