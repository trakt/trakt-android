package tv.trakt.trakt.widgets.widget.continuewatching

import tv.trakt.trakt.widgets.widget.continuewatching.data.ContinueWatchingWidgetDataSource

internal class ScrollableContinueWatchingWidget(
    dataSource: ContinueWatchingWidgetDataSource,
) : ContinueWatchingWidget(
        dataSource = dataSource,
        scrollable = true,
    )
