package tv.trakt.trakt.core.comments.ui.richtext

import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight.Companion.W600
import androidx.compose.ui.text.style.TextOverflow.Companion.Ellipsis
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.common.helpers.preview.PreviewData
import tv.trakt.trakt.core.comments.model.CommentMention
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.usertier.AvatarVariant
import tv.trakt.trakt.ui.components.usertier.UserAvatar
import tv.trakt.trakt.ui.theme.TraktTheme

private val MentionListMaxHeight = 160.dp

@Composable
internal fun MentionList(
    mentions: List<CommentMention>,
    onPick: (CommentMention) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(max = MentionListMaxHeight)
            .verticalScroll(rememberScrollState(), overscrollEffect = null),
    ) {
        mentions.forEach { mention ->
            MentionListItem(
                mention = mention,
                onClick = { onPick(mention) },
            )
        }
    }
}

@Composable
internal fun MentionListItem(
    mention: CommentMention,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    avatarSize: Dp = 32.dp,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = spacedBy(10.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .onClick(throttle = false, indication = true, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
    ) {
        MentionAvatar(
            mention = mention,
            modifier = Modifier.size(avatarSize),
        )

        val isUser = mention.user != null
        val title = if (isUser) mention.detail ?: mention.name else mention.name
        val secondary = if (isUser) mention.detail?.let { mention.name } else mention.detail

        Text(
            text = title,
            color = TraktTheme.colors.textPrimary,
            style = TraktTheme.typography.paragraphSmall.copy(fontWeight = W600),
            maxLines = 1,
            overflow = Ellipsis,
            modifier = Modifier.weight(1F, fill = false),
        )

        secondary?.let {
            Text(
                text = it,
                color = TraktTheme.colors.textSecondary,
                style = TraktTheme.typography.meta,
                maxLines = 1,
                overflow = Ellipsis,
            )
        }
    }
}

@Composable
private fun MentionAvatar(
    mention: CommentMention,
    modifier: Modifier = Modifier,
) {
    if (mention.user != null) {
        UserAvatar(
            user = mention.user,
            borderColor = Color.Transparent,
            ringEnabled = false,
            variant = AvatarVariant.Thumb,
            modifier = modifier,
        )
        return
    }

    val placeholder = painterResource(R.drawable.ic_person_placeholder)
    AsyncImage(
        model = mention.imageUrl,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        alignment = Alignment.TopCenter,
        error = placeholder,
        fallback = placeholder,
        modifier = modifier.clip(CircleShape),
    )
}

@Preview(showBackground = true, backgroundColor = 0xFF212427)
@Composable
private fun Preview() {
    TraktTheme {
        MentionList(
            mentions = listOf(
                CommentMention(
                    name = "@jane_doe",
                    href = "",
                    detail = "Jane Doe",
                    group = CommentMention.Group.Friends,
                    user = PreviewData.user1,
                ),
                CommentMention(name = "Steve Carell", href = "", detail = "Michael Scott"),
                CommentMention(name = "Rainn Wilson", href = ""),
            ),
            onPick = {},
        )
    }
}
