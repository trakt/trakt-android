package tv.trakt.trakt.widgets.widget.continuewatching.actions

import android.content.Context
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import timber.log.Timber
import tv.trakt.trakt.common.model.toTraktId
import tv.trakt.trakt.core.offline.model.OfflineQueuedException
import tv.trakt.trakt.resources.R
import tv.trakt.trakt.widgets.widget.continuewatching.ContinueWatchingWidgetUpdater
import tv.trakt.trakt.widgets.widget.continuewatching.data.ContinueWatchingWidgetDataSource
import tv.trakt.trakt.widgets.widget.continuewatching.usecases.WidgetAddToHistoryUseCase

internal val ITEM_KEY_PARAM = ActionParameters.Key<String>("itemKey")
internal val EPISODE_ID_PARAM = ActionParameters.Key<Int>("episodeId")

/** Marks the tapped episode watched, mirroring the check button on the Up Next home section. */
internal class MarkWatchedAction :
    ActionCallback,
    KoinComponent {
    private val dataSource: ContinueWatchingWidgetDataSource by inject()
    private val addToHistoryUseCase: WidgetAddToHistoryUseCase by inject()
    private val updater: ContinueWatchingWidgetUpdater by inject()

    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        val itemKey = parameters[ITEM_KEY_PARAM] ?: return
        val episodeId = parameters[EPISODE_ID_PARAM] ?: return

        dataSource.setPendingItem(itemKey)
        // A live session recomposes off the data source; this covers an idle widget without one.
        updater.render(glanceId)

        try {
            addToHistoryUseCase.addToHistory(episodeId = episodeId.toTraktId())
        } catch (error: CancellationException) {
            throw error
        } catch (error: OfflineQueuedException) {
            showMessage(context, R.string.text_offline_queued_message)
        } catch (error: Exception) {
            Timber.w(error, "Failed to mark episode %d as watched from the widget", episodeId)
            showMessage(context, R.string.error_text_unexpected_error_short)
        } finally {
            dataSource.setPendingItem(null)
            updater.render(glanceId)
        }
    }

    // The widget has no snackbar host, so a failure surfaces the same way a launcher error would.
    private suspend fun showMessage(
        context: Context,
        @StringRes messageRes: Int,
    ) {
        withContext(Dispatchers.Main) {
            Toast
                .makeText(
                    context,
                    messageRes,
                    Toast.LENGTH_SHORT,
                )
                .show()
        }
    }
}
