package tv.trakt.trakt.ui.components.backdropimage

import android.annotation.SuppressLint
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.ColorImage
import coil3.annotation.ExperimentalCoilApi
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePreviewHandler
import coil3.compose.LocalAsyncImagePreviewHandler
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.google.firebase.Firebase
import com.google.firebase.remoteconfig.remoteConfig
import org.koin.androidx.compose.koinViewModel
import tv.trakt.trakt.common.firebase.FirebaseConfig.RemoteKey.MOBILE_BACKGROUND_IMAGE_URL
import tv.trakt.trakt.ui.extensions.isAtLeastLarge
import tv.trakt.trakt.ui.theme.HorizontalImageAspectRatio
import tv.trakt.trakt.ui.theme.TraktTheme

internal const val PARALLAX_RATIO = 0.75F

@Composable
internal fun ScrollableBackdropImage(
    modifier: Modifier = Modifier,
    imageUrl: String? = null,
    imageAlpha: Float = TraktTheme.colors.backgroundImageAlpha,
    showProfileImage: Boolean = false,
    translation: Float,
) {
    val localPreview = LocalInspectionMode.current
    if (!localPreview) {
        BackdropImage(
            imageUrl = imageUrl,
            imageAlpha = imageAlpha,
            showProfileImage = showProfileImage,
            modifier = modifier.graphicsLayer {
                translationY = translation * PARALLAX_RATIO
            },
        )
    }
}

@Composable
internal fun ScrollableBackdropImage(
    scrollState: ScrollState,
    modifier: Modifier = Modifier,
    imageUrl: String? = null,
    imageAlpha: Float = TraktTheme.colors.backgroundImageAlpha,
    showProfileImage: Boolean = false,
) {
    val localPreview = LocalInspectionMode.current
    if (!localPreview) {
        BackdropImage(
            imageUrl = imageUrl,
            imageAlpha = imageAlpha,
            showProfileImage = showProfileImage,
            modifier = modifier.graphicsLayer {
                translationY = -PARALLAX_RATIO * scrollState.value
            },
        )
    }
}

@Composable
internal fun ScrollableBackdropImage(
    scrollState: LazyListState,
    modifier: Modifier = Modifier,
    imageUrl: String? = null,
    imageAlpha: Float = TraktTheme.colors.backgroundImageAlpha,
    showProfileImage: Boolean = false,
) {
    val localPreview = LocalInspectionMode.current

    val firstItemVisible by remember {
        derivedStateOf { scrollState.firstVisibleItemIndex == 0 }
    }

    if (!localPreview) {
        BackdropImage(
            imageUrl = imageUrl,
            imageAlpha = imageAlpha,
            showProfileImage = showProfileImage,
            modifier = modifier.graphicsLayer {
                if (firstItemVisible) {
                    translationY = (-PARALLAX_RATIO * scrollState.firstVisibleItemScrollOffset)
                } else {
                    alpha = 0F
                }
            },
        )
    }
}

@Composable
internal fun ScrollableBackdropImage(
    scrollState: LazyGridState,
    modifier: Modifier = Modifier,
    imageUrl: String? = null,
    imageAlpha: Float = TraktTheme.colors.backgroundImageAlpha,
    showProfileImage: Boolean = false,
) {
    val firstItemVisible by remember {
        derivedStateOf { scrollState.firstVisibleItemIndex == 0 }
    }

    BackdropImage(
        imageUrl = imageUrl,
        imageAlpha = imageAlpha,
        showProfileImage = showProfileImage,
        modifier = modifier.graphicsLayer {
            if (firstItemVisible) {
                translationY = (-PARALLAX_RATIO * scrollState.firstVisibleItemScrollOffset)
            } else {
                alpha = 0F
            }
        },
    )
}

@Composable
private fun rememberUserImageUrl(
    imageUrl: String?,
    showProfileImage: Boolean,
    viewModel: BackdropImageViewModel = koinViewModel(),
): String? {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(imageUrl, showProfileImage) {
        if (showProfileImage) {
            viewModel.loadUserImage()
        }
    }

    return state.userImageUrl
}

@SuppressLint("ConfigurationScreenWidthHeight")
@Composable
private fun BackdropImage(
    imageUrl: String?,
    imageAlpha: Float,
    modifier: Modifier = Modifier,
    showProfileImage: Boolean = false,
) {
    val configuration = LocalConfiguration.current
    val inspection = LocalInspectionMode.current

    val userImageUrl = when {
        inspection -> null
        else -> rememberUserImageUrl(imageUrl, showProfileImage)
    }

    val imageUrl = remember(imageUrl, userImageUrl, showProfileImage) {
        when {
            inspection -> imageUrl // For preview.
            !imageUrl.isNullOrBlank() -> imageUrl
            !showProfileImage -> remoteBackgroundImageUrl()
            userImageUrl == null -> null // Show nothing while loading the user image.
            !userImageUrl.isNullOrBlank() -> userImageUrl
            else -> remoteBackgroundImageUrl()
        }
    }

    val isLight = TraktTheme.colors.isLight
    val grayscaleColorFilter = remember(isLight) {
        ColorFilter.colorMatrix(
            ColorMatrix().apply {
                setToSaturation(0F)
            },
        )
    }

    val background = TraktTheme.colors.backgroundPrimary
    val linearGradient = remember(isLight) {
        Brush.verticalGradient(
            colors = listOf(
                background.copy(alpha = 0.5F),
                background,
            ),
            startY = 0.0f,
        )
    }

    val windowClass = currentWindowAdaptiveInfo().windowSizeClass
    Box(
        modifier = modifier
            .width(configuration.screenWidthDp.dp)
            .aspectRatio(
                when {
                    windowClass.isAtLeastLarge() -> HorizontalImageAspectRatio * 2.5F
                    else -> HorizontalImageAspectRatio
                },
            ),
    ) {
        AsyncImage(
            model = ImageRequest.Builder(LocalContext.current)
                .data(imageUrl)
                .crossfade(true)
                .build(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            colorFilter = grayscaleColorFilter,
            modifier = Modifier
                .fillMaxSize()
                .alpha(imageAlpha),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(linearGradient),
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .height(3.dp)
                .fillMaxWidth()
                .background(background)
                .graphicsLayer {
                    translationY = 1.dp.toPx()
                },
        )
    }
}

private fun remoteBackgroundImageUrl(): String? {
    return Firebase.remoteConfig.getString(MOBILE_BACKGROUND_IMAGE_URL).ifBlank { null }
}

@OptIn(ExperimentalCoilApi::class)
@Preview(
    device = "id:tv_4k",
    showBackground = true,
    backgroundColor = 0xFF131517,
)
@Composable
private fun BackdropImagePreview() {
    TraktTheme {
        val previewHandler = AsyncImagePreviewHandler {
            ColorImage(Color.LightGray.toArgb())
        }
        CompositionLocalProvider(LocalAsyncImagePreviewHandler provides previewHandler) {
            BackdropImage(
                imageUrl = "https://trakt.tv/assets/placeholders/thumb/fanart-96d5731216f272365311029c1d1a9388.png",
                imageAlpha = 0.4F,
            )
        }
    }
}
