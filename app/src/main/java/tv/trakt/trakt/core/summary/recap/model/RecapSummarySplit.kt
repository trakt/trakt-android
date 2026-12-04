package tv.trakt.trakt.core.summary.recap.model

import java.text.BreakIterator

internal fun splitRecapSummary(summary: String): List<String> {
    val paragraphs = summary.trim().split(Regex("\\n{2,}"))
    if (paragraphs.size > 1) {
        return listOf(paragraphs.first(), paragraphs.drop(1).joinToString(" ").replace('\n', ' '))
    }

    val text = paragraphs.firstOrNull().orEmpty()
    val iterator = BreakIterator.getSentenceInstance()
    iterator.setText(text)
    val first = iterator.next()
    if (first == BreakIterator.DONE) return listOf(text.trim())

    return listOf(text.substring(0, first).trim(), text.substring(first).trim())
        .filter { it.isNotEmpty() }
}
