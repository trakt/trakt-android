package tv.trakt.trakt.core.profile.sections.thismonth.all

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment.Companion.CenterVertically
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.helpers.extensions.nowLocal
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.common.helpers.extensions.rememberNumberFormat
import tv.trakt.trakt.common.model.UserStats
import tv.trakt.trakt.core.profile.sections.thismonth.model.AllTimeStats
import tv.trakt.trakt.core.profile.sections.thismonth.model.ProfileStats
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.TraktHeader
import tv.trakt.trakt.ui.components.vip.VipBanner
import tv.trakt.trakt.ui.components.vip.onUpsellSeen
import tv.trakt.trakt.ui.theme.TraktTheme
import java.time.Month
import kotlin.math.roundToInt

private val TileShape = RoundedCornerShape(16.dp)

private data class StatTile(
    @param:StringRes val labelRes: Int,
    val value: Int?,
)

private data class StatSection(
    @param:StringRes val titleRes: Int,
    val tiles: List<StatTile>,
)

@Composable
internal fun AllTimeStatsView(
    stats: ProfileStats,
    modifier: Modifier = Modifier,
    isVip: Boolean = false,
    onYearClick: (year: Int) -> Unit = {},
    onVipClick: () -> Unit = {},
    onVipSeen: () -> Unit = {},
) {
    val sections = remember(stats) { stats.toSections() }
    val currentYear = remember {
        val now = nowLocal()
        if (now.month == Month.JANUARY) now.year - 1 else now.year
    }

    Column(
        verticalArrangement = spacedBy(20.dp),
        modifier = modifier.verticalScroll(rememberScrollState(), overscrollEffect = null),
    ) {
        TraktHeader(
            title = stringResource(R.string.page_title_all_time_stats),
        )

        sections.forEach { section ->
            Column(verticalArrangement = spacedBy(8.dp)) {
                Text(
                    text = stringResource(section.titleRes),
                    color = TraktTheme.colors.textSecondary,
                    style = TraktTheme.typography.heading6,
                )

                section.tiles.chunked(3).forEach { row ->
                    Row(
                        horizontalArrangement = spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        row.forEach { tile ->
                            StatTileView(
                                tile = tile,
                                locked = !isVip,
                                onVipClick = onVipClick,
                                modifier = Modifier.weight(1F),
                            )
                        }
                        repeat(3 - row.size) {
                            Spacer(modifier = Modifier.weight(1F))
                        }
                    }
                }
            }
        }

        if (!isVip) {
            VipBanner(
                containerShape = TileShape,
                title = stringResource(R.string.text_vip_upsell_dive_deeper),
                description = stringResource(R.string.text_vip_upsell_more_stats),
                onClick = onVipClick,
                modifier = Modifier
                    .padding(top = 4.dp)
                    .onUpsellSeen(onVipSeen),
            )
        }

        Column(
            verticalArrangement = spacedBy(8.dp),
            modifier = Modifier.padding(top = 0.dp),
        ) {
            Text(
                text = stringResource(R.string.tab_text_more),
                color = TraktTheme.colors.textSecondary,
                style = TraktTheme.typography.heading6,
            )
            ReviewLink(
                text = stringResource(R.string.button_text_year_in_review, (currentYear - 1).toString()),
                iconRes = R.drawable.ic_history,
                onClick = { onYearClick(currentYear - 1) },
            )
            ReviewLink(
                text = stringResource(R.string.button_text_year_to_date),
                iconRes = R.drawable.ic_calendar,
                onClick = { onYearClick(currentYear) },
            )
        }
    }
}

@Composable
private fun StatTileView(
    tile: StatTile,
    modifier: Modifier = Modifier,
    locked: Boolean,
    onVipClick: () -> Unit = {},
) {
    Column(
        verticalArrangement = spacedBy(2.dp),
        modifier = modifier
            .shadow(TraktTheme.colors.shadowDynamicSmall, TileShape)
            .background(TraktTheme.colors.dialogOnContainer, TileShape)
            .padding(horizontal = 12.dp, vertical = 11.dp),
    ) {
        Text(
            text = stringResource(tile.labelRes),
            color = TraktTheme.colors.textSecondary,
            style = TraktTheme.typography.cardSubtitle,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        if (tile.value == null && locked) {
            Icon(
                painter = painterResource(R.drawable.ic_private_eye),
                contentDescription = null,
                tint = TraktTheme.colors.textPrimary,
                modifier = Modifier
                    .size(20.dp)
                    .onClick(onClick = onVipClick),
            )
        } else {
            Text(
                text = tile.value?.let { rememberNumberFormat(it) } ?: "-",
                color = TraktTheme.colors.textPrimary,
                style = TraktTheme.typography.heading3.copy(
                    fontSize = 20.sp,
                    letterSpacing = 0.02.sp,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.height(24.dp),
            )
        }
    }
}

@Composable
private fun ReviewLink(
    text: String,
    @DrawableRes iconRes: Int,
    onClick: () -> Unit,
) {
    Row(
        verticalAlignment = CenterVertically,
        horizontalArrangement = spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .shadow(TraktTheme.colors.shadowDynamicSmall, TileShape)
            .background(TraktTheme.colors.dialogOnContainer, TileShape)
            .onClick(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = TraktTheme.colors.textPrimary,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = text,
            color = TraktTheme.colors.textPrimary,
            style = TraktTheme.typography.heading6,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1F),
        )
        Icon(
            painter = painterResource(R.drawable.ic_chevron_right),
            contentDescription = null,
            tint = TraktTheme.colors.textPrimary,
            modifier = Modifier.size(14.dp),
        )
    }
}

private fun ProfileStats.toSections(): List<StatSection> {
    val remote = allTime?.remote
    return listOf(
        StatSection(
            titleRes = R.string.header_stats_watched,
            tiles = listOf(
                StatTile(R.string.label_stats_episodes, remote?.episodesWatched ?: allEpisodesCount),
                StatTile(R.string.label_stats_shows, remote?.showsWatched ?: allShowsCount),
                StatTile(R.string.label_stats_movies, remote?.moviesWatched ?: allMoviesCount),
                StatTile(R.string.label_stats_plays, remote?.totalPlays ?: allPlaysCount),
                StatTile(R.string.label_stats_hours, remote?.let { (it.totalMinutes / 60.0).roundToInt() }),
            ),
        ),
        StatSection(
            titleRes = R.string.header_stats_contributions,
            tiles = listOf(
                StatTile(R.string.label_stats_ratings, remote?.ratings ?: allTime?.ratingsCount),
                StatTile(R.string.label_stats_comments, remote?.comments ?: allTime?.commentsCount),
                StatTile(R.string.stat_text_lists, remote?.lists),
            ),
        ),
        StatSection(
            titleRes = R.string.header_stats_progress,
            tiles = listOf(
                StatTile(R.string.tag_text_started, remote?.progressStarted),
                StatTile(R.string.label_stats_finished, remote?.progressFinished),
                StatTile(R.string.tag_text_dropped, remote?.progressDropped),
            ),
        ),
    )
}

@PreviewTraktLightDark
@Composable
private fun Preview() {
    TraktThemePreview {
        AllTimeStatsView(
            isVip = true,
            stats = ProfileStats(
                allMoviesCount = 145,
                allShowsCount = 87,
                allEpisodesCount = 2310,
                allTime = AllTimeStats(
                    remote = UserStats(
                        totalMinutes = 123_456_789,
                        totalPlays = 4_217,
                        moviesWatched = 145,
                        showsWatched = 87,
                        episodesWatched = 2310,
                        ratings = 512,
                        comments = 34,
                        lists = 12,
                        progressStarted = 40,
                        progressFinished = 30,
                        progressDropped = 5,
                    ),
                ),
            ),
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun PreviewFree() {
    TraktThemePreview {
        AllTimeStatsView(
            isVip = false,
            stats = ProfileStats(
                allMoviesCount = 145,
                allShowsCount = 87,
                allEpisodesCount = 2310,
                allPlaysCount = 2601,
                playsCount = 2601,
                allTime = AllTimeStats(
                    ratingsCount = 512,
                    commentsCount = 34,
                ),
            ),
        )
    }
}
