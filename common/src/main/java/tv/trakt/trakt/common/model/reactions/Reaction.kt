package tv.trakt.trakt.common.model.reactions

enum class Reaction(
    val emoji: String,
    val value: String,
) {
    Like("👍", "like"),
    Dislike("👎", "dislike"),
    Love("❤️", "love"),
    Laugh("😂", "laugh"),
    Shocked("😮", "shocked"),
    Bravo("👏", "bravo"),
    Spoiler("🫣", "spoiler"),
    ;

    companion object {
        fun fromValue(value: String): Reaction? {
            return entries.find { it.value.equals(value, ignoreCase = true) }
        }
    }
}
