package tv.trakt.trakt.core.search.views

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import tv.trakt.trakt.common.core.search.model.SearchFilter
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.InputField
import tv.trakt.trakt.ui.theme.TraktTheme

internal val searchHeaderHeight = 120.dp

private val headerShape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp)

@Composable
internal fun SearchHeader(
    queryState: TextFieldState,
    filter: SearchFilter,
    containerAlpha: Float,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester = remember { FocusRequester() },
    onFilterClick: (SearchFilter) -> Unit = {},
) {
    val headerHeight = WindowInsets.statusBars.asPaddingValues()
        .calculateTopPadding()
        .plus(searchHeaderHeight)

    val animatedContainerAlpha by animateFloatAsState(
        targetValue = containerAlpha,
        animationSpec = tween(),
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(headerHeight)
            .clip(headerShape)
            .background(TraktTheme.colors.navigationHeaderContainer.copy(alpha = animatedContainerAlpha)),
    ) {
        Column(
            verticalArrangement = spacedBy(12.dp),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(
                    start = TraktTheme.spacing.mainPageHorizontalSpace,
                    end = TraktTheme.spacing.mainPageHorizontalSpace,
                    bottom = TraktTheme.spacing.mainPageHorizontalSpace,
                ),
        ) {
            InputField(
                state = queryState,
                placeholder = stringResource(filter.placeholderRes),
                icon = painterResource(R.drawable.ic_search_off),
                shape = CircleShape,
                border = 1.dp,
                containerColor = Color.Transparent,
                endSlot = {
                    if (queryState.text.isNotBlank()) {
                        Icon(
                            painter = painterResource(R.drawable.ic_close),
                            contentDescription = null,
                            tint = TraktTheme.colors.textSecondary,
                            modifier = Modifier
                                .size(18.dp)
                                .onClick {
                                    queryState.clearText()
                                },
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester),
            )

            SearchFiltersList(
                selectedFilter = filter,
                onFilterClick = onFilterClick,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@PreviewTraktLightDark
@Composable
private fun Preview() {
    TraktThemePreview {
        SearchHeader(
            queryState = rememberTextFieldState(),
            filter = SearchFilter.Media,
            containerAlpha = 0.98F,
        )
    }
}
