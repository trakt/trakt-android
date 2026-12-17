package tv.trakt.trakt.wear.core.checkin

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.wear.compose.foundation.pager.PagerState
import androidx.wear.compose.foundation.pager.VerticalPager
import androidx.wear.compose.foundation.pager.rememberPagerState
import androidx.wear.compose.material3.AlertDialog
import androidx.wear.compose.material3.AlertDialogDefaults
import androidx.wear.compose.material3.CircularProgressIndicator
import androidx.wear.compose.material3.CircularProgressIndicatorDefaults
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ProgressIndicatorDefaults
import androidx.wear.compose.material3.SwipeToDismissBox
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.VerticalPagerScaffold
import coil3.compose.AsyncImage
import kotlinx.coroutines.delay
import org.koin.androidx.compose.koinViewModel
import tv.trakt.trakt.common.core.wear.WearCheckIn
import tv.trakt.trakt.common.helpers.LoadingState
import tv.trakt.trakt.common.helpers.extensions.nowUtcInstant
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.common.helpers.extensions.rememberDurationFormat
import tv.trakt.trakt.common.helpers.extensions.timeFormat
import tv.trakt.trakt.common.helpers.extensions.toLocal
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.wear.core.checkin.components.CheckInActionsView
import tv.trakt.trakt.wear.core.checkin.components.CheckInRatingView
import tv.trakt.trakt.wear.core.checkin.components.CheckInTriviaView
import tv.trakt.trakt.wear.ui.theme.TraktTheme
import java.time.Instant
import kotlin.math.roundToLong
import kotlin.time.Duration.Companion.seconds

// Keeps the progress ring off the bezel.
private val ringPadding = 5.dp

// Keeps the text inside the visible area of a round screen.
private val contentPadding = 32.dp
private val contentSpacing = 0.dp
private val logoSize = 32.dp

private const val PAGE_COUNT = 3
private const val PAGE_PROGRESS = 0
private const val PAGE_RATING = 1

// The ring leaves a gap at 3 o'clock, where the page indicator sits.
private const val RING_GAP_ANGLE = 14F
private const val FULL_CIRCLE_ANGLE = 360F

// The fanart is a faint backdrop inside the ring: the text on top of it has to stay readable.
private const val FANART_ALPHA = 0.3F

// Share of the radius that stays fully visible before the image fades out towards the ring.
private const val FANART_FADE_START = 0.6F
private val fanartGap = 2.dp

// Below this the ring draws a dot or a stub that is easy to miss right after a check-in starts.
private const val RING_MIN_PROGRESS = 0.04F

@Composable
internal fun CheckInScreen(viewModel: CheckInViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refresh()
    }

    CheckInContent(
        state = state,
        onRateClick = viewModel::rate,
        onStopClick = viewModel::stopCheckIn,
    )
}

@Composable
private fun CheckInContent(
    state: CheckInState,
    modifier: Modifier = Modifier,
    onRateClick: (Int) -> Unit = {},
    onStopClick: () -> Unit = {},
) {
    var now by remember { mutableStateOf(nowUtcInstant()) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(1.seconds)
            now = nowUtcInstant()
        }
    }

    val checkIn = state.checkIn?.takeIf { now.toEpochMilli() < it.endsAtMillis }
    var triviaVisible by rememberSaveable(checkIn?.startedAtMillis) { mutableStateOf(false) }
    val pagerState = rememberPagerState(pageCount = { PAGE_COUNT })

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxSize()
            .background(TraktTheme.colors.backgroundPrimary),
    ) {
        if (checkIn != null && triviaVisible) {
            SwipeToDismissBox(
                onDismissed = { triviaVisible = false },
            ) { isBackground ->
                if (isBackground) {
                    ActiveView(
                        checkIn = checkIn,
                        now = now,
                        stopping = state.stopping,
                        pagerState = pagerState,
                        onRateClick = onRateClick,
                        onStopClick = onStopClick,
                        onTriviaClick = {},
                    )
                } else {
                    CheckInTriviaView(facts = checkIn.trivia)
                }
            }
        } else if (checkIn != null) {
            ActiveView(
                checkIn = checkIn,
                now = now,
                stopping = state.stopping,
                pagerState = pagerState,
                onRateClick = onRateClick,
                onStopClick = onStopClick,
                onTriviaClick = { triviaVisible = true },
            )
        } else if (state.loading == LoadingState.Done) {
            EmptyView()
        }
    }
}

@Composable
private fun ActiveView(
    checkIn: WearCheckIn,
    now: Instant,
    stopping: Boolean,
    pagerState: PagerState,
    onRateClick: (Int) -> Unit,
    onStopClick: () -> Unit,
    onTriviaClick: () -> Unit,
) {
    var confirmStop by remember { mutableStateOf(false) }

    VerticalPagerScaffold(pagerState = pagerState) {
        VerticalPager(
            state = pagerState,
        ) { page ->
            if (page == PAGE_PROGRESS) {
                ProgressView(
                    checkIn = checkIn,
                    now = now,
                )
            } else if (page == PAGE_RATING) {
                CheckInRatingView(
                    rating = checkIn.rating,
                    onRateClick = onRateClick,
                )
            } else {
                CheckInActionsView(
                    triviaAvailable = checkIn.trivia.isNotEmpty(),
                    stopping = stopping,
                    onTriviaClick = onTriviaClick,
                    onStopClick = { confirmStop = true },
                )
            }
        }
    }

    AlertDialog(
        visible = confirmStop,
        onDismissRequest = { confirmStop = false },
        title = {
            Text(text = stringResource(R.string.confirmation_title_stop_checkin))
        },
        text = {
            Text(
                text = stringResource(R.string.warning_prompt_stop_checkin, checkIn.title),
                textAlign = TextAlign.Center,
            )
        },
        confirmButton = {
            AlertDialogDefaults.ConfirmButton(
                onClick = {
                    confirmStop = false
                    onStopClick()
                },
            )
        },
        dismissButton = {
            AlertDialogDefaults.DismissButton(
                onClick = { confirmStop = false },
            )
        },
    )
}

@Composable
private fun ProgressView(
    checkIn: WearCheckIn,
    now: Instant,
) {
    var endsAtMode by rememberSaveable { mutableStateOf(true) }

    val season = checkIn.season
    val episode = checkIn.episode

    val secondsLeft = ((checkIn.expiresAtMillis - now.toEpochMilli()) / 1000).coerceAtLeast(0)
    val durationText = when {
        secondsLeft > 60 -> rememberDurationFormat((secondsLeft / 60F).roundToLong())
        else -> "<${rememberDurationFormat(1)}"
    }

    val timeFormatter = timeFormat()
    val endsAtText = remember(checkIn.expiresAtMillis, timeFormatter) {
        Instant.ofEpochMilli(checkIn.expiresAtMillis).toLocal().format(timeFormatter)
    }

    val ringStrokeWidth = CircularProgressIndicatorDefaults.largeStrokeWidth

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.fillMaxSize(),
    ) {
        if (checkIn.fanartUrl != null) {
            AsyncImage(
                model = checkIn.fanartUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = FANART_ALPHA,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(ringPadding + ringStrokeWidth + fanartGap)
                    // Offscreen, so the fade erases the image only and not what is behind it.
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    .drawWithContent {
                        drawContent()
                        drawRect(
                            brush = Brush.radialGradient(
                                FANART_FADE_START to Color.Black,
                                1F to Color.Transparent,
                            ),
                            blendMode = BlendMode.DstIn,
                        )
                    },
            )
        }

        CircularProgressIndicator(
            progress = { checkIn.progressAt(now).coerceAtLeast(RING_MIN_PROGRESS) },
            colors = ProgressIndicatorDefaults.colors(
                indicatorColor = TraktTheme.colors.accentPalette.shade400,
                trackColor = TraktTheme.colors.chipContainer.copy(alpha = 0.75F),
            ),
            strokeWidth = ringStrokeWidth,
            startAngle = RING_GAP_ANGLE,
            endAngle = FULL_CIRCLE_ANGLE - RING_GAP_ANGLE,
            modifier = Modifier
                .fillMaxSize()
                .padding(ringPadding),
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(contentSpacing, Alignment.CenterVertically),
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding),
        ) {
            Text(
                text = stringResource(R.string.button_text_checkin),
                style = MaterialTheme.typography.bodyExtraSmall,
                color = TraktTheme.colors.textSecondary,
                maxLines = 1,
            )
            Text(
                text = checkIn.title,
                style = MaterialTheme.typography.titleMedium,
                color = TraktTheme.colors.textPrimary,
                textAlign = TextAlign.Center,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = when {
                    season != null && episode != null -> {
                        stringResource(R.string.episode_footer_season_episode, season, episode)
                    }
                    checkIn.afterCredits > 0 -> {
                        listOf(
                            stringResource(R.string.header_post_credits),
                            checkIn.afterCredits.toString(),
                        ).joinToString(" • ")
                    }
                    else -> {
                        stringResource(R.string.translated_value_type_movie)
                    }
                },
                style = MaterialTheme.typography.bodySmall,
                color = TraktTheme.colors.textSecondary,
                maxLines = 1,
            )
            Text(
                text = when {
                    endsAtMode -> stringResource(R.string.text_ends_at, endsAtText)
                    else -> stringResource(R.string.tag_text_remaining_duration, durationText)
                },
                style = MaterialTheme.typography.bodySmall,
                color = TraktTheme.colors.textPrimary,
                maxLines = 1,
                modifier = Modifier.onClick { endsAtMode = !endsAtMode },
            )
        }
    }
}

@Composable
private fun EmptyView() {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_shows_movies),
            contentDescription = null,
            tint = TraktTheme.colors.textPrimary,
            modifier = Modifier.size(logoSize),
        )
        Text(
            text = stringResource(R.string.text_checkin_empty),
            style = MaterialTheme.typography.bodySmall,
            color = TraktTheme.colors.textSecondary,
            textAlign = TextAlign.Center,
        )
    }
}

private fun WearCheckIn.progressAt(now: Instant): Float {
    val total = expiresAtMillis - startedAtMillis
    if (total <= 0) {
        return 1F
    }
    return ((now.toEpochMilli() - startedAtMillis).toFloat() / total).coerceIn(0F, 1F)
}

@Preview(device = "id:wearos_small_round", showSystemUi = true)
@Composable
private fun PreviewEpisode() {
    val now = remember { nowUtcInstant().toEpochMilli() }
    TraktTheme {
        CheckInContent(
            state = CheckInState(
                checkIn = WearCheckIn(
                    title = "Severance",
                    startedAtMillis = now - 900_000,
                    expiresAtMillis = now + 1_900_000,
                    endsAtMillis = now + 1_800_000,
                    season = 2,
                    episode = 5,
                ),
                loading = LoadingState.Done,
            ),
        )
    }
}

@Preview(device = "id:wearos_large_round", showSystemUi = true)
@Composable
private fun PreviewMovie() {
    val now = remember { nowUtcInstant().toEpochMilli() }
    TraktTheme {
        CheckInContent(
            state = CheckInState(
                checkIn = WearCheckIn(
                    title = "The Lord of the Rings: The Fellowship of the Ring",
                    startedAtMillis = now - 7_000_000,
                    expiresAtMillis = now + 4_800_000,
                    endsAtMillis = now + 4_200_000,
                    afterCredits = 12,
                    trivia = listOf("The Shire scenes were filmed on a working sheep farm."),
                ),
                loading = LoadingState.Done,
            ),
        )
    }
}

@Preview(device = "id:wearos_small_round", showSystemUi = true)
@Composable
private fun PreviewEmpty() {
    TraktTheme {
        CheckInContent(
            state = CheckInState(loading = LoadingState.Done),
        )
    }
}
