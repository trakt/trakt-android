package tv.trakt.trakt.wear.core.checkin.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonColors
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.Text
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.wear.ui.theme.TraktTheme

// Keeps the buttons inside the visible area of a round screen.
private val contentPadding = 20.dp
private val contentSpacing = 6.dp

// One size for every action icon keeps the label at the same offset on each button.
private val iconSize = 20.dp

@Composable
internal fun CheckInActionsView(
    triviaAvailable: Boolean,
    stopping: Boolean,
    modifier: Modifier = Modifier,
    onTriviaClick: () -> Unit = {},
    onStopClick: () -> Unit = {},
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(contentSpacing, Alignment.CenterVertically),
        modifier = modifier
            .fillMaxSize()
            .padding(contentPadding),
    ) {
        if (triviaAvailable) {
            ActionButton(
                iconRes = R.drawable.ic_trivia,
                textRes = R.string.list_title_trivia,
                onClick = onTriviaClick,
            )
        }
        ActionButton(
            iconRes = R.drawable.ic_close,
            textRes = R.string.button_text_stop,
            enabled = !stopping,
            colors = ButtonDefaults.filledTonalButtonColors(),
            onClick = onStopClick,
        )
    }
}

@Composable
private fun ActionButton(
    @DrawableRes iconRes: Int,
    @StringRes textRes: Int,
    enabled: Boolean = true,
    colors: ButtonColors = ButtonDefaults.buttonColors(),
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        colors = colors,
        icon = {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                modifier = Modifier.size(iconSize),
            )
        },
        label = {
            Text(text = stringResource(textRes))
        },
        modifier = Modifier.fillMaxWidth(),
    )
}

@Preview(device = "id:wearos_small_round", showSystemUi = true)
@Composable
private fun Preview() {
    TraktTheme {
        CheckInActionsView(
            triviaAvailable = true,
            stopping = false,
        )
    }
}

@Preview(device = "id:wearos_small_round", showSystemUi = true)
@Composable
private fun PreviewNoTrivia() {
    TraktTheme {
        CheckInActionsView(
            triviaAvailable = false,
            stopping = false,
        )
    }
}
