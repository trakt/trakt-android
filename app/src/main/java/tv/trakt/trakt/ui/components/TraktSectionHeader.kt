package tv.trakt.trakt.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.theme.TraktTheme

@Composable
internal fun TraktSectionHeader(
    modifier: Modifier = Modifier,
    title: String,
    subtitle: String? = null,
    maxSubtitleLength: Int = Int.MAX_VALUE,
    maxSubtitleLines: Int = 1,
    chevron: Boolean = true,
    collapsed: Boolean = false,
    collapsable: Boolean = true,
    extraIcon: @Composable (() -> Unit)? = null,
    onCollapseClick: () -> Unit = {},
) {
    val animateRotation by animateFloatAsState(
        targetValue = if (collapsed) -180F else 0F,
        animationSpec = tween(200),
        label = "rotation",
    )

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = spacedBy(7.dp),
            modifier = Modifier.weight(1F, false),
        ) {
            TraktHeader(
                title = title,
                subtitle = when {
                    !collapsed && subtitle != null -> subtitle
                    else -> null
                },
                maxSubtitleLength = maxSubtitleLength,
                maxSubtitleLines = maxSubtitleLines,
                modifier = Modifier.weight(1F, false),
            )

            if (!collapsed && chevron) {
                Icon(
                    painter = painterResource(R.drawable.ic_chevron_right),
                    contentDescription = null,
                    tint = TraktTheme.colors.textPrimary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = spacedBy(12.dp),
            modifier = Modifier.padding(start = 16.dp),
        ) {
            if (extraIcon != null && !collapsed) {
                extraIcon()
            }

            if (collapsable) {
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_dropdown),
                    contentDescription = null,
                    tint = TraktTheme.colors.textSecondary,
                    modifier = Modifier
                        .rotate(animateRotation)
                        .size(16.dp)
                        .onClick(onClick = onCollapseClick),
                )
            }
        }
    }
}

@Preview(
    device = "id:pixel_5",
    showBackground = true,
    backgroundColor = 0xFF131517,
    locale = "us",
)
@Composable
private fun Preview() {
    TraktTheme {
        TraktSectionHeader(
            title = "Trending Movies",
            collapsed = false,
        )
    }
}

@Preview(
    device = "id:pixel_5",
    showBackground = true,
    backgroundColor = 0xFF131517,
    locale = "us",
)
@Composable
private fun Preview2() {
    TraktTheme {
        TraktSectionHeader(
            title = "Trending Movies",
            subtitle = "Subtitle Lorem Ipsum",
            collapsed = false,
        )
    }
}

@Preview(
    device = "id:pixel_5",
    showBackground = true,
    backgroundColor = 0xFF131517,
    locale = "us",
)
@Composable
private fun Preview3() {
    TraktTheme {
        TraktSectionHeader(
            title = "Lorem ipsum dolor  elit. ",
            subtitle = "Subtitle Lorem Ipsum",
            collapsed = false,
            extraIcon = {
                Icon(
                    painter = painterResource(R.drawable.ic_more_vertical),
                    contentDescription = null,
                    tint = TraktTheme.colors.textPrimary,
                    modifier = Modifier
                        .padding(start = 10.dp, end = 6.dp)
                        .size(14.dp),
                )
            },
        )
    }
}

@Preview(
    device = "id:pixel_5",
    showBackground = true,
    backgroundColor = 0xFF131517,
    locale = "ar",
)
@Composable
private fun PreviewRtl() {
    TraktTheme {
        TraktSectionHeader(
            title = "الأفلام الشائعة",
            subtitle = "عنوان فرعي",
            collapsed = false,
        )
    }
}
