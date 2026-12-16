package tv.trakt.trakt.widgets.widget.continuewatching

import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import tv.trakt.trakt.widgets.widget.continuewatching.data.ContinueWatchingWidgetDataSource

internal class ScrollableContinueWatchingWidgetReceiver :
    GlanceAppWidgetReceiver(),
    KoinComponent {
    private val dataSource: ContinueWatchingWidgetDataSource by inject()

    override val glanceAppWidget: GlanceAppWidget
        get() = ScrollableContinueWatchingWidget(dataSource)
}
