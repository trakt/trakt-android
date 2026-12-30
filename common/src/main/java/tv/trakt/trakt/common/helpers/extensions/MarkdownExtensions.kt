package tv.trakt.trakt.common.helpers.extensions

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontWeight.Companion.Bold
import androidx.compose.ui.text.font.FontWeight.Companion.ExtraBold
import androidx.compose.ui.text.font.FontWeight.Companion.W500
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import java.net.URI
import java.net.URISyntaxException

private const val TRAKT_HOST = "trakt.tv"

private class MarkdownStyle(
    val linkColor: Color?,
    val linkWeight: FontWeight,
    val linksBoldOnly: Boolean,
    val mentionColor: Color?,
    val headingColor: Color?,
    val spoilers: MarkdownSpoilers?,
) {
    var nextSpoilerIndex = 0
}

class MarkdownSpoilers(
    val hiddenStyle: SpanStyle,
    val revealed: Set<Int> = emptySet(),
    val onReveal: ((Int) -> Unit)? = null,
)

private val HEADING = Regex("^#{1,6}\\s+(.*)$")
private val BULLET = Regex("^\\s*[-*+]\\s+(.*)$")
private val ORDERED = Regex("^\\s*(\\d+)[.)]\\s+(.*)$")
private val QUOTE = Regex("^>\\s?(.*)$")
private val MENTION = Regex("@[a-zA-Z0-9_]+")
private val LINK = Regex("\\[([^\\]\\n]+)]\\([^)\\s]+\\)")

private val MULTILINE_SPOILER = Regex(
    pattern = "\\[spoiler](.*?)\\[/spoiler]",
    options = setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
)
private val LINE_BREAK = Regex("\\s*\\n\\s*")
private val REPEATED_BLANK_LINES = Regex("\\n(?:[^\\S\\n]*\\n){2,}")

private const val INLINE_PATTERN =
    "\\\\(?<esc>[\\\\`*_~\\[\\]()#>+.!-])" +
        "|`(?<code>[^`]+)`" +
        "|\\[(?<label>[^\\]]+)]\\((?<href>https?://(?:[^\\s()]|\\([^\\s()]*\\))+)\\)" +
        "|(?<url>https?://(?:[^\\s<>()]|\\([^\\s<>()]*\\))*(?:[^\\s<>().,;:!?]|\\([^\\s<>()]*\\)))" +
        "|\\*\\*(?<bold>.+?)\\*\\*" +
        "|__(?<bold2>.+?)__" +
        "|~~(?<strike>.+?)~~" +
        "|\\*(?<italic>[^*\\s](?:.*?[^*\\s])?)\\*" +
        "|(?<![\\p{L}\\p{N}_])_(?<italic2>[^_\\s](?:.*?[^_\\s])?)_(?![\\p{L}\\p{N}_])"

private val INLINE = Regex(INLINE_PATTERN)
private val INLINE_WITH_SPOILERS = Regex("(?i:\\[spoiler])(?<spoiler>.*?)(?i:\\[/spoiler])|$INLINE_PATTERN")

/** Replaces `[label](url)` links with their label. */
fun String.stripMarkdownLinks(): String {
    return replace(LINK, "$1")
}

/** Removes all markdown syntax and keeps the text, for surfaces that cannot style it. */
fun String.stripMarkdown(): String {
    return toMarkdownText().text
}

/**
 * Links are limited to http(s) urls on trakt.tv and its subdomains; any other url is plain text.
 * Links are also rendered as plain text when [linkColor] is null.
 * Set [linksBoldOnly] to render links as non-clickable [linkWeight] text in the surrounding colour.
 * Pass [mentionColor] to also highlight @mentions.
 * Pass [headingColor] to colour `#` headings.
 * Pass [spoilers] to render `[spoiler]...[/spoiler]` spans with [MarkdownSpoilers.hiddenStyle] until revealed.
 */
fun String.toMarkdownText(
    linkColor: Color? = null,
    linkWeight: FontWeight = ExtraBold,
    linksBoldOnly: Boolean = false,
    mentionColor: Color? = null,
    headingColor: Color? = null,
    spoilers: MarkdownSpoilers? = null,
): AnnotatedString {
    val style = MarkdownStyle(
        linkColor = linkColor,
        linkWeight = linkWeight,
        linksBoldOnly = linksBoldOnly,
        mentionColor = mentionColor,
        headingColor = headingColor,
        spoilers = spoilers,
    )
    val source = if (spoilers == null) this else replace(MULTILINE_SPOILER) { it.value.replace(LINE_BREAK, " ") }
    return buildAnnotatedString {
        source.replace(REPEATED_BLANK_LINES, "\n\n").lines().forEachIndexed { index, line ->
            if (index > 0) append('\n')
            appendBlock(line.trimEnd(), style)
        }
    }
}

private fun AnnotatedString.Builder.appendBlock(
    line: String,
    style: MarkdownStyle,
) {
    HEADING.matchEntire(line)?.let {
        val headingStyle = SpanStyle(
            color = style.headingColor ?: Color.Unspecified,
            fontWeight = Bold,
        )
        withStyle(headingStyle) { appendInline(it.groupValues[1], style) }
        return
    }
    BULLET.matchEntire(line)?.let {
        append("•  ")
        appendInline(it.groupValues[1], style)
        return
    }
    ORDERED.matchEntire(line)?.let {
        append("${it.groupValues[1]}.  ")
        appendInline(it.groupValues[2], style)
        return
    }
    QUOTE.matchEntire(line)?.let {
        withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { appendInline(it.groupValues[1], style) }
        return
    }
    appendInline(line, style)
}

private fun AnnotatedString.Builder.appendInline(
    text: String,
    style: MarkdownStyle,
    links: Boolean = true,
) {
    var cursor = 0
    val inline = if (style.spoilers == null) INLINE else INLINE_WITH_SPOILERS
    for (match in inline.findAll(text)) {
        appendPlain(text.substring(cursor, match.range.first), style)
        cursor = match.range.last + 1

        val groups = match.groups
        val spoiler = if (style.spoilers == null) null else groups["spoiler"]?.value
        val escaped = groups["esc"]?.value
        val code = groups["code"]?.value
        val label = groups["label"]?.value
        val href = groups["href"]?.value
        val url = groups["url"]?.value
        val bold = groups["bold"]?.value ?: groups["bold2"]?.value
        val strike = groups["strike"]?.value
        val italic = groups["italic"]?.value ?: groups["italic2"]?.value

        when {
            spoiler != null -> {
                appendSpoiler(spoiler.trim(), style, links)
            }
            escaped != null -> {
                append(escaped)
            }
            code != null -> {
                withStyle(SpanStyle(fontFamily = FontFamily.Monospace)) { append(code) }
            }
            label != null && href != null -> {
                appendLink(label, href, style, links)
            }
            url != null -> {
                appendLink(url, url, style, links)
            }
            bold != null -> {
                withStyle(SpanStyle(fontWeight = Bold)) { appendInline(bold, style, links) }
            }
            strike != null -> {
                withStyle(SpanStyle(textDecoration = TextDecoration.LineThrough)) {
                    appendInline(strike, style, links)
                }
            }
            italic != null && !links -> {
                appendInline(italic, style, links)
            }
            italic != null -> {
                withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                    appendInline(italic, style, links)
                }
            }
        }
    }
    appendPlain(text.substring(cursor), style)
}

private fun AnnotatedString.Builder.appendSpoiler(
    text: String,
    style: MarkdownStyle,
    links: Boolean,
) {
    val spoilers = checkNotNull(style.spoilers)
    val index = style.nextSpoilerIndex++
    if (index in spoilers.revealed) {
        appendInline(text, style, links)
        return
    }

    val onReveal = spoilers.onReveal
    if (onReveal == null) {
        withStyle(spoilers.hiddenStyle) { appendInline(text, style, links = false) }
        return
    }
    withLink(LinkAnnotation.Clickable(tag = "spoiler-$index", linkInteractionListener = { onReveal(index) })) {
        withStyle(spoilers.hiddenStyle) { appendInline(text, style, links = false) }
    }
}

private fun AnnotatedString.Builder.appendLink(
    label: String,
    url: String,
    style: MarkdownStyle,
    linksEnabled: Boolean,
) {
    if (!linksEnabled) {
        append(label)
        return
    }
    if (!isTraktUrl(url)) {
        appendInline(label, style, links = false)
        return
    }
    if (style.linksBoldOnly) {
        withStyle(SpanStyle(fontWeight = style.linkWeight)) { appendInline(label, style, links = false) }
        return
    }
    val linkColor = style.linkColor
    if (linkColor == null) {
        append(label)
        return
    }
    val linkStyle = SpanStyle(
        color = linkColor,
        fontWeight = style.linkWeight,
        fontStyle = FontStyle.Normal,
        textDecoration = TextDecoration.None,
    )
    withLink(LinkAnnotation.Url(url, TextLinkStyles(style = linkStyle))) {
        appendInline(label, style, links = false)
    }
}

private fun isTraktUrl(url: String): Boolean {
    val uri = try {
        URI(url)
    } catch (e: URISyntaxException) {
        return false
    }
    val host = uri.host?.lowercase() ?: return false
    return host == TRAKT_HOST || host.endsWith(".$TRAKT_HOST")
}

private fun AnnotatedString.Builder.appendPlain(
    text: String,
    style: MarkdownStyle,
) {
    val mentionColor = style.mentionColor
    if (mentionColor == null) {
        append(text)
        return
    }

    var cursor = 0
    for (match in MENTION.findAll(text)) {
        append(text.substring(cursor, match.range.first))
        withStyle(SpanStyle(color = mentionColor, fontWeight = W500)) { append(match.value) }
        cursor = match.range.last + 1
    }
    append(text.substring(cursor))
}
