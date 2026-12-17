package tv.trakt.trakt.wear.core.checkin.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.Text
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.wear.ui.theme.TraktTheme

private val factShape = RoundedCornerShape(24.dp)
private val factPadding = 12.dp

@Composable
internal fun CheckInTriviaView(
    facts: List<String>,
    modifier: Modifier = Modifier,
) {
    val listState = rememberScalingLazyListState()

    ScreenScaffold(
        scrollState = listState,
        modifier = modifier.background(TraktTheme.colors.backgroundPrimary),
    ) { contentPadding ->
        ScalingLazyColumn(
            state = listState,
            contentPadding = contentPadding,
        ) {
            item {
                ListHeader {
                    Text(
                        text = stringResource(R.string.list_title_trivia),
                        color = TraktTheme.colors.textPrimary,
                        style = MaterialTheme.typography.titleSmall,
                    )
                }
            }
            items(facts) { fact ->
                Text(
                    text = fact,
                    style = MaterialTheme.typography.bodySmall,
                    color = TraktTheme.colors.triviaText,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(TraktTheme.colors.commentContainer, factShape)
                        .padding(factPadding),
                )
            }
        }
    }
}

@Preview(device = "id:wearos_small_round", showSystemUi = true)
@Composable
private fun Preview() {
    TraktTheme {
        CheckInTriviaView(
            facts = listOf(
                "The office set was built with ceilings so the cameras could shoot from low angles.",
                "The opening credits were animated before the first episode finished filming.",
            ),
        )
    }
}
