package tv.trakt.trakt.core.offline

import android.content.res.Resources
import tv.trakt.trakt.core.offline.model.OfflineSyncResult
import tv.trakt.trakt.resources.R

/** A failure outranks the synced count: it is the part the user has to act on. */
internal fun OfflineSyncResult.toMessage(resources: Resources): String {
    return when {
        failed == 1 -> resources.getString(R.string.text_offline_sync_failed_message_one)
        failed > 1 -> resources.getString(R.string.text_offline_sync_failed_message_other, failed.toString())
        synced == 1 -> resources.getString(R.string.text_offline_synced_message_one)
        else -> resources.getString(R.string.text_offline_synced_message_other, synced.toString())
    }
}
