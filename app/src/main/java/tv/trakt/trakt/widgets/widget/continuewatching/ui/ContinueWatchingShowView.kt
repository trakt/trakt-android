package tv.trakt.trakt.widgets.widget.continuewatching.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.CircularProgressIndicator
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.layout.size
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.widgets.ui.WidgetDimensions
import tv.trakt.trakt.widgets.ui.WidgetMediaCard
import tv.trakt.trakt.widgets.ui.WidgetProgressChip
import tv.trakt.trakt.widgets.ui.WidgetTheme
import tv.trakt.trakt.widgets.widget.continuewatching.ContinueWatchingWidgetItem
import tv.trakt.trakt.widgets.widget.continuewatching.actions.EPISODE_ID_PARAM
import tv.trakt.trakt.widgets.widget.continuewatching.actions.ITEM_KEY_PARAM
import tv.trakt.trakt.widgets.widget.continuewatching.actions.MarkWatchedAction
import tv.trakt.trakt.widgets.widgetTargetIntent

@Composable
internal fun ContinueWatchingShowView(
    item: ContinueWatchingWidgetItem.Show,
    width: Dp,
    imageHeight: Dp,
    modifier: GlanceModifier = GlanceModifier,
) {
    val context = LocalContext.current

    WidgetMediaCard(
        title = item.title,
        subtitle = item.episodeText,
        image = item.image,
        width = width,
        imageHeight = imageHeight,
        onImageClick = actionStartActivity(context.widgetTargetIntent(item.imageTarget)),
        onTitleClick = actionStartActivity(context.widgetTargetIntent(item.titleTarget)),
        modifier = modifier,
        footerAction = {
            when {
                item.loading -> {
                    CircularProgressIndicator(
                        color = WidgetTheme.colors.textSecondary,
                        modifier = GlanceModifier.size(WidgetDimensions.checkIconSize),
                    )
                }

                item.episodeId != null -> {
                    Image(
                        provider = ImageProvider(R.drawable.ic_check_2),
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(WidgetTheme.colors.textPrimary),
                        modifier = GlanceModifier
                            .size(WidgetDimensions.checkIconSize)
                            .clickable(
                                actionRunCallback<MarkWatchedAction>(
                                    parameters = actionParametersOf(
                                        ITEM_KEY_PARAM to item.key,
                                        EPISODE_ID_PARAM to item.episodeId,
                                    ),
                                ),
                            ),
                    )
                }
            }
        },
        chipContent = {
            WidgetProgressChip(
                startText = item.runtimeText,
                width = width - WidgetDimensions.spacingMedium,
                height = WidgetDimensions.chipHeight,
                progress = item.progress,
                endText = item.remainingEpisodesText,
            )
        },
    )
}
