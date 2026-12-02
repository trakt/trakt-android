package tv.trakt.trakt.common.helpers.streamingservices

enum class StreamingServiceApp(
    val packageId: String,
) {
    Amazon("com.amazon.avod.thirdpartyclient"),
    Netflix("com.netflix.mediaclient"),
    Apple("com.apple.atve.androidtv.appletv"),
    Hbo("com.wbd.stream"),
    Hulu("com.hulu.plus"),
    Disney("com.disney.disneyplus"),
    Peacock("com.peacocktv.peacockandroid"),
    Paramount("com.cbs.app"),
    Espn("com.espn.score_center"),
    Amc("com.amcplus.amcfullepisodes"),
    Rakuten("tv.wuaki"),
    Starz("com.bydeluxe.d3.android.program.starz"),
    Youtube("com.google.android.apps.youtube.unplugged"),
    Sling("com.sling"),
    Discovery("com.discovery.discoveryplus.mobile"),
    Britbox("com.britbox.us"),
    Fubo("tv.fubo.mobile"),
    Vix("com.batanga.vix"),
    Curiositystream("com.curiosity.curiositystream"),
    Dazn("com.dazn"),
    Crunchyroll("com.crunchyroll.crunchyroid"),
    Tubi("com.tubitv"),
    Pluto("tv.pluto.android"),
    Roku("com.roku.web.trc"),
    Freevee("com.amazon.imdb.tv"),
    Shudder("com.dramafever.shudder"),
    Acorn("com.acorn.tv"),
    Philo("com.philo.philo.google"),
    Kanopy("com.kanopy"),
    Vudu("air.com.vudu.air.DownloaderTablet"),
    Hallmark("com.feeln.android"),
    Fandango("air.com.vudu.air.DownloaderTablet"),
    Plex("com.plexapp.android"),
    Tnt("com.turner.tnt.android.networkapp"),
    ;

    companion object Companion {
        fun findFromSource(source: String): StreamingServiceApp? {
            return entries.firstOrNull {
                source.replace("_", "").contains(it.name, ignoreCase = true) ||
                    source.contains(it.packageId, ignoreCase = true)
            }
        }
    }
}
