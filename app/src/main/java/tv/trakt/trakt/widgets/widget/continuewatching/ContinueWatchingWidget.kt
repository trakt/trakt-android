package tv.trakt.trakt.widgets.widget.continuewatching

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.Preferences
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.Text
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import tv.trakt.trakt.MainActivity
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.widgets.WidgetIntentTarget
import tv.trakt.trakt.widgets.data.widgetAppearance
import tv.trakt.trakt.widgets.model.WidgetAppearance
import tv.trakt.trakt.widgets.model.WidgetBackground
import tv.trakt.trakt.widgets.ui.WidgetDimensions
import tv.trakt.trakt.widgets.ui.WidgetTheme
import tv.trakt.trakt.widgets.widget.continuewatching.data.ContinueWatchingWidgetDataSource
import tv.trakt.trakt.widgets.widget.continuewatching.ui.ContinueWatchingMovieView
import tv.trakt.trakt.widgets.widget.continuewatching.ui.ContinueWatchingShowView
import tv.trakt.trakt.widgets.widgetTargetIntent
import androidx.glance.appwidget.action.actionStartActivity as actionStartActivityIntent

private const val ITEMS_PER_ROW = 2

/** Every card bitmap rides in one RemoteViews payload, so the scrollable list is capped. */
internal const val MAX_ITEM_COUNT = 10

private val CONTENT_PADDING_TOP = WidgetDimensions.spacingRegular - 2.dp
private val CONTENT_PADDING_BOTTOM = WidgetDimensions.spacingRegular + 1.dp

internal class ContinueWatchingWidget(
    private val dataSource: ContinueWatchingWidgetDataSource,
) : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(
        context: Context,
        id: GlanceId,
    ) {
        withContext(Dispatchers.IO) {
            dataSource.refresh(
                context = context,
                limit = MAX_ITEM_COUNT,
            )
        }

        provideContent {
            WidgetContent(
                state = dataSource.state,
                appearance = currentState<Preferences>().widgetAppearance(),
            )
        }
    }
}

@Composable
private fun WidgetContent(
    state: ContinueWatchingWidgetState,
    appearance: WidgetAppearance,
) {
    WidgetTheme(theme = appearance.theme) {
        WidgetBody(
            state = state,
            appearance = appearance,
        )
    }
}

@Composable
private fun WidgetBody(
    state: ContinueWatchingWidgetState,
    appearance: WidgetAppearance,
) {
    val context = LocalContext.current

    val cardWidth = getCardWidth(widgetWidth = LocalSize.current.width)

    Column(
        modifier = GlanceModifier
            .fillMaxSize(),
    ) {
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(
                    when (appearance.background) {
                        WidgetBackground.Solid -> WidgetTheme.colors.backgroundPrimary
                        WidgetBackground.SemiTransparent -> WidgetTheme.colors.backgroundTranslucent
                        WidgetBackground.None -> WidgetTheme.colors.backgroundNone
                    },
                )
                .appWidgetBackground()
                .cornerRadius(android.R.dimen.system_app_widget_background_radius)
                .padding(horizontal = WidgetDimensions.spacingLarge)
                .padding(top = CONTENT_PADDING_TOP),
        ) {
            if (appearance.titleVisible) {
                HeaderView(
                    modifier = GlanceModifier.fillMaxWidth(),
                )
                Spacer(
                    modifier = GlanceModifier
                        .height(WidgetDimensions.spacingSmall),
                )
            }

            Spacer(
                modifier = GlanceModifier
                    .height(WidgetDimensions.spacingMedium),
            )

            when {
                state.error -> {
                    Text(
                        text = context.getString(R.string.error_text_unexpected_error_short),
                        style = WidgetTheme.textStyles.message,
                        maxLines = 3,
                    )
                }

                state.items.isEmpty() -> {
                    Text(
                        text = context.getString(R.string.text_cta_up_next),
                        style = WidgetTheme.textStyles.message,
                        maxLines = 3,
                    )
                }

                else -> {
                    ItemsListView(
                        items = state.items,
                        cardWidth = cardWidth,
                    )
                }
            }
        }
    }
}

@Composable
private fun HeaderView(modifier: GlanceModifier = GlanceModifier) {
    val context = LocalContext.current

    Row(
        verticalAlignment = Alignment.Vertical.CenterVertically,
        modifier = modifier,
    ) {
        Text(
            text = context.getString(R.string.list_title_up_next),
            style = WidgetTheme.textStyles.heading,
            maxLines = 1,
            modifier = GlanceModifier
                .defaultWeight()
                .clickable(
                    actionStartActivityIntent(
                        context.widgetTargetIntent(WidgetIntentTarget.UpNext),
                    ),
                ),
        )

        Image(
            provider = ImageProvider(R.drawable.ic_trakt_icon),
            contentDescription = null,
            colorFilter = ColorFilter.tint(WidgetTheme.colors.textPrimary),
            modifier = GlanceModifier
                .size(WidgetDimensions.headerIconSize)
                .clickable(actionStartActivity(MainActivity::class.java)),
        )
    }
}

// Glance has no arrangement spacing, so the gaps between rows come from `Spacer`.
// Glance LazyColumn has no overscrollEffect parameter.
@Suppress("MissingOverscrollEffect")
@Composable
private fun ItemsListView(
    items: List<ContinueWatchingWidgetItem>,
    cardWidth: Dp,
) {
    LazyColumn(modifier = GlanceModifier.fillMaxSize()) {
        items.chunked(ITEMS_PER_ROW).forEachIndexed { index, rowItems ->
            item {
                Column(modifier = GlanceModifier.fillMaxWidth()) {
                    if (index > 0) {
                        Spacer(modifier = GlanceModifier.height(WidgetDimensions.spacingRegular))
                    }

                    ItemsRowView(
                        items = rowItems,
                        cardWidth = cardWidth,
                    )
                }
            }
        }

        item {
            Spacer(modifier = GlanceModifier.height(CONTENT_PADDING_BOTTOM))
        }
    }
}

@Composable
private fun ItemsRowView(
    items: List<ContinueWatchingWidgetItem>,
    cardWidth: Dp,
) {
    Row(modifier = GlanceModifier.fillMaxWidth()) {
        items.forEachIndexed { index, item ->
            if (index > 0) {
                Spacer(modifier = GlanceModifier.width(WidgetDimensions.rowSpace))
            }

            when (item) {
                is ContinueWatchingWidgetItem.Show -> {
                    ContinueWatchingShowView(
                        item = item,
                        width = cardWidth,
                    )
                }
                is ContinueWatchingWidgetItem.Movie -> {
                    ContinueWatchingMovieView(
                        item = item,
                        width = cardWidth,
                    )
                }
            }
        }
    }
}

private fun getCardWidth(widgetWidth: Dp): Dp {
    val gaps = WidgetDimensions.rowSpace * (ITEMS_PER_ROW - 1)
    val available = widgetWidth - WidgetDimensions.spacingLarge * 2 - gaps

    return (available / ITEMS_PER_ROW).coerceAtLeast(0.dp)
}
