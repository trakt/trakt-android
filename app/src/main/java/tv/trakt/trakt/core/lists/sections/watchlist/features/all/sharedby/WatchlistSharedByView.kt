package tv.trakt.trakt.core.lists.sections.watchlist.features.all.sharedby

import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.persistentListOf
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.helpers.preview.PreviewData
import tv.trakt.trakt.common.model.RecommendedBy
import tv.trakt.trakt.common.model.User
import tv.trakt.trakt.core.summary.social.recommendedby.ui.SharedByItemCard
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.TraktHeader
import tv.trakt.trakt.ui.theme.TraktTheme

@Composable
internal fun WatchlistSharedByView(
    recommendedBy: RecommendedBy,
    modifier: Modifier = Modifier,
    onUserClick: (User) -> Unit = {},
) {
    LazyColumn(
        verticalArrangement = spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 12.dp),
        overscrollEffect = null,
        modifier = modifier.fillMaxWidth(),
    ) {
        item(key = "header") {
            TraktHeader(
                title = stringResource(R.string.list_title_shared_by),
                subtitle = when (val count = recommendedBy.totalCount) {
                    1 -> stringResource(R.string.text_person_count, count)
                    else -> stringResource(R.string.text_people_count, count)
                },
                modifier = Modifier.padding(bottom = 4.dp),
            )
        }

        items(
            items = recommendedBy.users,
            key = { it.ids.trakt.value },
        ) { user ->
            SharedByItemCard(
                user = user,
                containerColor = TraktTheme.colors.dialogOnContainer,
                onClick = { onUserClick(user) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@PreviewTraktLightDark
@Composable
private fun Preview() {
    TraktThemePreview {
        WatchlistSharedByView(
            recommendedBy = RecommendedBy(
                users = persistentListOf(PreviewData.user1),
                otherCount = 0,
            ),
        )
    }
}
