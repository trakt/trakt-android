package tv.trakt.trakt.widgets.widget.continuewatching

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import timber.log.Timber
import tv.trakt.trakt.common.helpers.extensions.rethrowCancellation
import tv.trakt.trakt.widgets.widget.continuewatching.data.ContinueWatchingWidgetDataSource

/**
 * Pushes app-side changes into the home-screen widget. Callers own the "did anything change"
 * question: every refresh costs a request plus a bitmap decode per card.
 */
internal class ContinueWatchingWidgetUpdater(
    private val context: Context,
    private val dataSource: ContinueWatchingWidgetDataSource,
    private val scope: CoroutineScope,
) {
    /** No-ops for ids owned by other widgets, so config can render every updater blindly. */
    suspend fun render(appWidgetId: Int) {
        try {
            render(GlanceAppWidgetManager(context).getGlanceIdBy(appWidgetId))
        } catch (error: Exception) {
            error.rethrowCancellation {
                Timber.w(error, "Failed to render the Continue Watching widget %d", appWidgetId)
            }
        }
    }

    suspend fun render(glanceId: GlanceId) {
        val manager = GlanceAppWidgetManager(context)
        widgets()
            .firstOrNull { glanceId in manager.getGlanceIds(it.javaClass) }
            ?.update(context, glanceId)
    }

    fun refreshInBackground() {
        scope.launch { refresh() }
    }

    suspend fun refresh() {
        try {
            val manager = GlanceAppWidgetManager(context)
            val placed = widgets().filter { manager.getGlanceIds(it.javaClass).isNotEmpty() }
            if (placed.isEmpty()) return

            dataSource.refresh(context = context, limit = MAX_ITEM_COUNT)
            placed.forEach { it.updateAll(context) }
        } catch (error: Exception) {
            error.rethrowCancellation {
                Timber.w(error, "Failed to refresh the Continue Watching widget")
            }
        }
    }

    private fun widgets(): List<ContinueWatchingWidget> {
        return listOf(
            ContinueWatchingWidget(dataSource),
            ScrollableContinueWatchingWidget(dataSource),
        )
    }
}
