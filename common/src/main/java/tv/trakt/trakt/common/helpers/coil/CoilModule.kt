package tv.trakt.trakt.common.helpers.coil

import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.gif.AnimatedImageDecoder
import coil3.svg.SvgDecoder
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module
import kotlin.time.Duration.Companion.seconds

val coilModule = module {
    single<ImageLoader> {
        ImageLoader.Builder(androidContext())
            .timeout(15.seconds)
            .components {
                add(TimeoutInterceptor())
                add(FallbackInterceptor())
                add(
                    PosterLanguageInterceptor(
                        remoteSource = get(),
                        localSource = get(),
                        diskCache = { get<ImageLoader>().diskCache },
                    ),
                )
                add(
                    PortraitTokenInterceptor(
                        remoteSource = get(),
                        localSource = get(),
                    ),
                )
                add(SvgDecoder.Factory())
                add(AnimatedImageDecoder.Factory())
            }
            .build()
    }
}

fun registerCoilImageLoader(imageLoader: () -> ImageLoader) {
    SingletonImageLoader.setSafe { _ -> imageLoader() }
}
