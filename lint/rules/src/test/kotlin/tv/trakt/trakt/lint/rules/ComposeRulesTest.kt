package tv.trakt.trakt.lint.rules

import org.junit.Test

class ComposeRulesTest {
    @Test
    fun `inline random view model key is reported`() {
        UnrememberedViewModelKey(defaults).assertFindings(
            2,
            """
            fun Sheet() {
                View(viewModel = koinViewModel(key = Random.nextInt().toString()))
                View(viewModel = koinViewModel(key = UUID.randomUUID().toString(), parameters = { parametersOf(1) }))
            }
            """,
        )
    }

    @Test
    fun `remembered and stable view model keys pass`() {
        UnrememberedViewModelKey(defaults).assertFindings(
            0,
            """
            fun Sheet(item: Item) {
                val viewModelKey = remember(item) { nextInt().toString() }
                View(viewModel = koinViewModel(key = viewModelKey))
                View(viewModel = koinViewModel(key = remember(item) { nextInt().toString() }))
                View(viewModel = koinViewModel(key = item.id.toString()))
                View(viewModel = koinViewModel())
            }
            """,
        )
    }

    @Test
    fun `vertical scrollables need a null overscroll effect`() {
        MissingOverscrollEffect(defaults).assertFindings(
            3,
            """
            fun Content(effect: OverscrollEffect) {
                LazyColumn { }
                LazyVerticalGrid(columns = cells, overscrollEffect = effect) { }
                Column(modifier = Modifier.verticalScroll(state)) { }
                LazyColumn(overscrollEffect = null) { }
                LazyRow { }
            }
            """,
        )
    }

    @Test
    fun `light dark previews need the preview theme wrapper`() {
        PreviewThemeWrapper(defaults).assertFindings(
            1,
            """
            @PreviewTraktLightDark
            fun WrongPreview() {
                TraktTheme { Card() }
            }

            @PreviewTraktLightDark
            fun RightPreview() {
                TraktThemePreview { Card() }
            }

            @PreviewTraktDark
            fun DarkPreview() {
                TraktTheme { Card() }
            }
            """,
        )
    }

    @Test
    fun `text literals with words are reported outside previews`() {
        HardcodedComposeText(defaults).assertFindings(
            2,
            """
            fun Content(count: Int) {
                Text("Hello")
                Text(text = "${'$'}count episodes")
                Text(text = stringResource(R.string.title))
                Text("${'$'}count/10")
                Text("•")
            }

            @PreviewTraktLightDark
            fun Preview() {
                Text("Hello")
            }
            """,
        )
    }

    @Test
    fun `inline text styles and literal font sizes are reported`() {
        InlineTextStyle(defaults).assertFindings(
            2,
            """
            fun Content() {
                Text(text = title, style = TextStyle(color = color))
                Text(text = title, style = TraktTheme.typography.title.copy(fontSize = 12.sp))
                Text(text = title, style = TraktTheme.typography.title.copy(fontSize = size))
            }
            """,
        )
    }

    @Test
    fun `content descriptions and semantics are reported`() {
        AccessibilitySemantics(defaults).assertFindings(
            2,
            """
            fun Content() {
                Icon(painter = painter, contentDescription = "Close")
                Icon(painter = painter, contentDescription = null)
                Box(modifier = Modifier.semantics { role = Role.Button })
            }
            """,
        )
    }
}
