package tv.trakt.trakt.core.settings.categories.streaming.ui

import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import tv.trakt.trakt.common.helpers.extensions.PreviewTraktLightDark
import tv.trakt.trakt.common.helpers.extensions.countryFlag
import tv.trakt.trakt.common.helpers.extensions.countryLocale
import tv.trakt.trakt.common.helpers.extensions.onClick
import tv.trakt.trakt.helpers.extensions.TraktThemePreview
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.ui.components.InputField
import tv.trakt.trakt.ui.components.TraktHeader
import tv.trakt.trakt.ui.theme.TraktTheme

private data class CountryOption(
    val code: String,
    val name: String,
) {
    val flag: String? = countryFlag(code)
}

@Composable
internal fun StreamingCountryView(
    countries: ImmutableList<String>,
    current: String,
    modifier: Modifier = Modifier,
    onSelect: (String) -> Unit = { },
) {
    val searchState = rememberTextFieldState()
    val bottomPadding = 24.dp + WindowInsets.navigationBars
        .union(WindowInsets.ime)
        .asPaddingValues()
        .calculateBottomPadding()

    val options = remember(countries) {
        countries
            .map { CountryOption(it, countryLocale(it).displayCountry) }
            .sortedBy { it.name }
    }

    val term = searchState.text.trim().toString()
    val visible = remember(options, term) {
        options.filter { it.name.contains(term, ignoreCase = true) }
    }

    Column(
        verticalArrangement = spacedBy(16.dp),
        modifier = modifier.padding(horizontal = 24.dp),
    ) {
        TraktHeader(
            title = stringResource(R.string.label_streaming_country),
        )

        InputField(
            state = searchState,
            icon = painterResource(R.drawable.ic_search_off),
            placeholder = stringResource(R.string.input_placeholder_search_countries),
            containerColor = Color.Transparent,
            modifier = Modifier.fillMaxWidth(),
        )

        LazyColumn(
            overscrollEffect = null,
            contentPadding = PaddingValues(bottom = bottomPadding),
        ) {
            items(
                items = visible,
                key = { it.code },
            ) { option ->
                CountryRow(
                    option = option,
                    selected = option.code == current,
                    onClick = { onSelect(option.code) },
                )
            }
        }
    }
}

@Composable
private fun CountryRow(
    option: CountryOption,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .onClick(onClick = onClick)
            .padding(vertical = 14.dp),
    ) {
        Text(
            text = listOfNotNull(option.flag, option.name).joinToString("  "),
            style = TraktTheme.typography.paragraph,
            color = if (selected) TraktTheme.colors.textPrimary else TraktTheme.colors.textSecondary,
            modifier = Modifier.weight(1F),
        )
        if (selected) {
            Icon(
                painter = painterResource(R.drawable.ic_check),
                contentDescription = null,
                tint = TraktTheme.colors.accent,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@PreviewTraktLightDark
@Composable
private fun Preview() {
    TraktThemePreview {
        StreamingCountryView(
            countries = persistentListOf("us", "pl", "de", "gb"),
            current = "us",
        )
    }
}
