package tv.trakt.trakt.core.share.model

import java.net.URLEncoder

internal enum class ShareMethod(
    val value: String,
) {
    WhatsApp("whatsapp"),
    Telegram("telegram"),
    CopyLink("copy-link"),
}

internal fun whatsAppShareUrl(
    title: String,
    url: String,
): String = "https://wa.me/?text=${"$title $url".urlEncode()}"

internal fun telegramShareUrl(
    title: String,
    url: String,
): String = "https://t.me/share/url?url=${url.urlEncode()}&text=${title.urlEncode()}"

// Share links read a plus sign as a literal plus, so spaces need percent encoding.
private fun String.urlEncode(): String {
    return URLEncoder.encode(this, Charsets.UTF_8.name()).replace("+", "%20")
}
