package tv.trakt.trakt.core.comments.ui.richtext

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.helpers.preview.PreviewData
import tv.trakt.trakt.core.comments.model.CommentMention
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.InputField
import tv.trakt.trakt.ui.theme.TraktTheme

private val SearchBarHeight = 48.dp

@Composable
internal fun MentionPickerView(
    mentions: ImmutableList<CommentMention>,
    onPick: (CommentMention) -> Unit,
    modifier: Modifier = Modifier,
) {
    val searchState = rememberTextFieldState()
    val listState = rememberLazyListState()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    val query = searchState.text.toString()
    val groups = remember(mentions, query) {
        mentions.toMentionMatches(query).groupBy { it.group }
    }

    BackHandler(enabled = WindowInsets.isImeVisible) {
        keyboardController?.hide()
        focusManager.clearFocus()
    }

    LaunchedEffect(query) {
        listState.scrollToItem(0)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .imePadding(),
    ) {
        if (groups.isEmpty()) {
            Text(
                text = stringResource(R.string.text_no_matching_people),
                color = TraktTheme.colors.textSecondary,
                style = TraktTheme.typography.paragraphSmall,
                modifier = Modifier
                    .padding(top = SearchBarHeight)
                    .padding(horizontal = 24.dp, vertical = 8.dp),
            )
        }

        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = SearchBarHeight / 2 + 8.dp,
                bottom = 16.dp,
            ),
            overscrollEffect = null,
            modifier = Modifier
                .fillMaxSize()
                .padding(top = SearchBarHeight / 2),
        ) {
            groups.entries.forEachIndexed { index, (group, groupMentions) ->
                if (index > 0) {
                    item(key = "separator-$group") {
                        HorizontalDivider(
                            thickness = 1.dp,
                            color = TraktTheme.colors.separator,
                            modifier = Modifier.padding(8.dp),
                        )
                    }
                }

                items(
                    items = groupMentions,
                    key = { it.href },
                ) { mention ->
                    MentionListItem(
                        mention = mention,
                        avatarSize = 32.dp,
                        onClick = {
                            focusManager.clearFocus()
                            onPick(mention)
                        },
                    )
                }
            }
        }

        // The list is clipped at the bar's midline, so items vanish behind the opaque rounded bar.
        InputField(
            state = searchState,
            icon = painterResource(R.drawable.ic_search_off),
            placeholder = stringResource(R.string.input_placeholder_people_search),
            height = SearchBarHeight,
            containerColor = TraktTheme.colors.dialogContainer,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun Preview() {
    TraktThemePreview {
        MentionPickerView(
            mentions = persistentListOf(
                CommentMention(
                    name = "@jane_doe",
                    href = "jane",
                    detail = "Jane Doe",
                    group = CommentMention.Group.Friends,
                    user = PreviewData.user1,
                ),
                CommentMention(name = "Steve Carell", href = "steve", detail = "Michael Scott"),
                CommentMention(name = "Rainn Wilson", href = "rainn"),
            ),
            onPick = {},
        )
    }
}

@PreviewTraktLightDark
@Composable
private fun PreviewEmpty() {
    TraktThemePreview {
        MentionPickerView(
            mentions = persistentListOf(),
            onPick = {},
        )
    }
}
