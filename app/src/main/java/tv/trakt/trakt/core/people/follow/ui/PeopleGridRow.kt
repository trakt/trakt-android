package tv.trakt.trakt.core.people.follow.ui

import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import tv.trakt.trakt.ui.theme.TraktTheme

@Composable
internal fun <T> PeopleGridRow(
    items: List<T>,
    columns: Int,
    modifier: Modifier = Modifier,
    itemContent: @Composable (item: T, itemModifier: Modifier) -> Unit,
) {
    Row(
        horizontalArrangement = spacedBy(TraktTheme.spacing.mainGridHorizontalSpace),
        modifier = modifier.fillMaxWidth(),
    ) {
        items.forEach { item ->
            itemContent(item, Modifier.weight(1F))
        }
        repeat(columns - items.size) {
            Spacer(modifier = Modifier.weight(1F))
        }
    }
}

@Composable
internal fun PeopleGridSkeletonRow(
    columns: Int,
    modifier: Modifier = Modifier,
    count: Int = columns,
) {
    PeopleGridRow(
        items = List(count) { it },
        columns = columns,
        modifier = modifier,
    ) { _, itemModifier ->
        PersonFollowCardSkeleton(modifier = itemModifier)
    }
}
