package tv.trakt.trakt.core.offline.model

import java.io.IOException

/**
 * Thrown in place of a tracking request that was saved to the offline queue. The request did not
 * run, so callers leave their state untouched and must not report it as a failure.
 */
internal class OfflineQueuedException : IOException("Action saved to the offline queue")
