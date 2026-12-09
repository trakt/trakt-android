package tv.trakt.trakt.core.settings.categories.streaming.ui

import androidx.compose.animation.animateColor
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import tv.trakt.trakt.common.model.streamings.StreamingSource
import tv.trakt.trakt.ui.theme.TraktTheme

@Composable
internal fun StreamingServiceLogo(
    source: StreamingSource,
    modifier: Modifier = Modifier,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .aspectRatio(1F)
            .background(
                color = source.color ?: TraktTheme.colors.dialogOnContainer,
                shape = RoundedCornerShape(12.dp),
            )
            .padding(8.dp),
    ) {
        val logo = source.images.logo
        val channel = source.images.channel
        val contentColor = when (source.color) {
            null -> TraktTheme.colors.textPrimary
            else -> Color.White
        }

        when {
            logo.isNullOrBlank() -> {
                Text(
                    text = source.name,
                    style = TraktTheme.typography.meta,
                    color = contentColor,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            channel.isNullOrBlank() -> {
                AsyncImage(
                    model = "https://$logo",
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            else -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = spacedBy(4.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    AsyncImage(
                        model = "https://$logo",
                        contentDescription = null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1F),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.5F)
                            .height(1.dp)
                            .background(contentColor.copy(alpha = 0.6F)),
                    )
                    AsyncImage(
                        model = "https://$channel",
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(contentColor),
                        modifier = Modifier
                            .fillMaxWidth(0.7F)
                            .weight(0.5F),
                    )
                }
            }
        }
    }
}

@Composable
internal fun StreamingServiceLogoSkeleton(modifier: Modifier = Modifier) {
    val shimmerColor by rememberInfiniteTransition(label = "infiniteTransition")
        .animateColor(
            initialValue = TraktTheme.colors.skeletonPanelContainer,
            targetValue = TraktTheme.colors.skeletonPanelShimmer,
            animationSpec = infiniteRepeatable(
                animation = tween(1000),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "shimmerTransition",
        )

    Box(
        modifier = modifier
            .aspectRatio(1F)
            .background(
                color = shimmerColor,
                shape = RoundedCornerShape(12.dp),
            ),
    )
}
