package tv.trakt.trakt.common.auth.model

/**
 * Represents the state of an OAuth device token during the authentication process.
 *
 * @property value The HTTP status code associated with this state.
 */
enum class AuthDeviceTokenCode(
    val value: Int,
) {
    Pending(400),
    NotFound(404),
    AlreadyUsed(409),
    Expired(410),
    Denied(418),
    TooManyRequests(429),
    Unknown(0),
    ;

    companion object {
        fun fromHttpCode(code: Int): AuthDeviceTokenCode {
            return entries.find { it.value == code } ?: Unknown
        }
    }
}
