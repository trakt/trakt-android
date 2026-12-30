package tv.trakt.trakt.core.summary.people.helpers

internal const val POSITION_ACTING = "acting"
internal const val POSITION_SELF = "self"
internal const val POSITION_NARRATOR = "narrator"

internal fun toCharacterPosition(character: String): String {
    return when {
        character.contains(POSITION_NARRATOR, ignoreCase = true) -> POSITION_NARRATOR
        character.contains(POSITION_SELF, ignoreCase = true) -> POSITION_SELF
        else -> POSITION_ACTING
    }
}
