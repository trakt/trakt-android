package tv.trakt.trakt.core.summary.livingposter.ui

import android.graphics.Bitmap
import android.view.Surface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import coil3.compose.AsyncImagePainter
import coil3.compose.rememberAsyncImagePainter
import coil3.request.ImageRequest
import coil3.request.transformations
import coil3.toBitmap
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber
import tv.trakt.trakt.common.model.livingposter.LivingPoster
import tv.trakt.trakt.common.model.livingposter.LivingPosterEffect
import tv.trakt.trakt.core.summary.livingposter.model.LayerMotion
import tv.trakt.trakt.core.summary.livingposter.model.LivingPosterStackItem
import tv.trakt.trakt.core.summary.livingposter.model.Spring
import tv.trakt.trakt.core.summary.livingposter.model.Tilt
import tv.trakt.trakt.core.summary.livingposter.model.toStack
import tv.trakt.trakt.core.summary.livingposter.ui.painters.EffectPainter
import tv.trakt.trakt.core.summary.livingposter.ui.painters.EffectScene
import tv.trakt.trakt.core.summary.livingposter.ui.painters.EffectSources
import tv.trakt.trakt.core.summary.livingposter.ui.painters.LayerMotionShader
import tv.trakt.trakt.core.summary.livingposter.ui.painters.MotionSources
import tv.trakt.trakt.core.summary.livingposter.ui.painters.SkySample
import tv.trakt.trakt.core.summary.livingposter.ui.painters.UNIT_WIDTH
import tv.trakt.trakt.core.summary.livingposter.ui.painters.createEffectPainter
import tv.trakt.trakt.core.summary.livingposter.ui.painters.createNeonHalo
import tv.trakt.trakt.core.summary.livingposter.ui.painters.sampleLuminance

private val cardShape = RoundedCornerShape(24.dp)

private const val LAYER_MAX_SIZE_PX = 1000
private const val LAYER_TRAVEL = 0.006F
private const val MAX_LAYER_SHIFT = 1F
private const val PLANE_SCALE = 1F + 2F * LAYER_TRAVEL * MAX_LAYER_SHIFT
private const val TILT_STIFFNESS = 210F
private const val TILT_DAMPING = 20F
private const val MAX_FRAME_SECONDS = 1F / 30F

/** Draws the layered poster once every layer has loaded, reported through [onReady]. */
@Composable
internal fun LivingPosterStage(
    poster: LivingPoster,
    onReady: (Boolean) -> Unit,
    tiltEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val stack = remember(poster) { poster.toStack() }
    val painters = remember(stack) { stack.toPainters() }

    val layerPainters = stack
        .filterIsInstance<LivingPosterStackItem.Layer>()
        .associate { item -> key(item.key) { item.key to rememberLayerPainter(item.url) } }
    val shadowPainters = stack
        .filterIsInstance<LivingPosterStackItem.Layer>()
        .filter { it.isCutout }
        .associate { item -> key(item.key) { item.key to rememberLayerPainter(item.url, shadow = true) } }
    val maskPainters = stack
        .filterIsInstance<LivingPosterStackItem.Effect>()
        .mapNotNull { item -> item.maskUrl?.let { item.key to it } }
        .associate { (itemKey, url) -> key(itemKey) { itemKey to rememberLayerPainter(url) } }

    val layerStates = layerPainters.mapValues { (_, painter) -> painter.state.collectAsStateWithLifecycle().value }
    val layersLoaded = layerStates.values.all { it is AsyncImagePainter.State.Success }
    val maskStates = maskPainters.mapValues { (_, painter) -> painter.state.collectAsStateWithLifecycle().value }
    val masksSettled = maskStates.values.all {
        it is AsyncImagePainter.State.Success || it is AsyncImagePainter.State.Error
    }
    val readyMasks = maskPainters.filterKeys { maskStates[it] is AsyncImagePainter.State.Success }
    val shadowStates = shadowPainters.mapValues { (_, painter) -> painter.state.collectAsStateWithLifecycle().value }
    val readyShadows = shadowPainters.filterKeys { shadowStates[it] is AsyncImagePainter.State.Success }

    val motionMapUrl = remember(stack) { stack.firstNotNullOfOrNull { it.motion?.mapUrl } }
    val motionMapState = motionMapUrl
        ?.let { url -> key(url) { rememberLayerPainter(url).state.collectAsStateWithLifecycle().value } }
    val motionMapSettled = motionMapState == null ||
        motionMapState is AsyncImagePainter.State.Success ||
        motionMapState is AsyncImagePainter.State.Error

    val paintersPrepared by produceState(initialValue = false, painters) {
        withContext(Dispatchers.Default) { painters.values.forEach { it.prepare() } }
        value = true
    }
    val motionShaders by produceState<Map<String, LayerMotionShader>?>(initialValue = null, stack) {
        value = withContext(Dispatchers.Default) { stack.toMotionShaders() }
    }
    val backdropKey = remember(stack) {
        stack.firstNotNullOfOrNull { (it as? LivingPosterStackItem.Painted)?.sources?.backdrop }
    }
    val backdropState = backdropKey?.let { layerStates[it] } as? AsyncImagePainter.State.Success
    val backdropBitmap = remember(backdropState) { backdropState?.result?.image?.toBitmap() }
    val sky by rememberSkySample(stack, backdropState)
    val motionLayerBitmaps = remember(layerStates, motionShaders) {
        motionShaders.orEmpty().keys.associateWith { itemKey ->
            (layerStates[itemKey] as? AsyncImagePainter.State.Success)?.result?.image?.toBitmap()
        }
    }
    val motionMapBitmap = remember(motionMapState) {
        (motionMapState as? AsyncImagePainter.State.Success)?.result?.image?.toBitmap()
    }
    val inputsLoaded = layersLoaded && motionMapSettled && motionShaders != null
    val neonHalos by produceState<Map<String, Bitmap>?>(initialValue = null, inputsLoaded, stack) {
        if (!inputsLoaded) return@produceState
        value = withContext(Dispatchers.Default) { stack.toNeonHalos(motionLayerBitmaps, motionMapBitmap) }
    }
    val ready = inputsLoaded && masksSettled && paintersPrepared && neonHalos != null
    val currentOnReady by rememberUpdatedState(onReady)
    LaunchedEffect(ready) { currentOnReady(ready) }
    DisposableEffect(Unit) { onDispose { currentOnReady(false) } }

    val motion = rememberLivingPosterMotion(tiltEnabled)
    var motionStart by rememberSaveable(stack) { mutableStateOf<Float?>(null) }
    LaunchedEffect(ready) {
        if (ready && motionStart == null) {
            motionStart = motion.seconds
        }
    }
    val planeScale = if (tiltEnabled) PLANE_SCALE else 1F

    Canvas(
        modifier = modifier.graphicsLayer {
            shape = cardShape
            clip = true
            compositingStrategy = CompositingStrategy.Offscreen
        },
    ) {
        if (!ready) return@Canvas

        val frame = LivingPosterFrame(
            tiltX = motion.tiltX,
            tiltY = motion.tiltY,
            seconds = motion.seconds,
        )

        val painting = StackPainting(
            frame = frame,
            layers = layerPainters,
            shadows = readyShadows,
            masks = readyMasks,
            painters = painters,
            backdropBitmap = backdropBitmap,
            sky = sky,
            motion = MotionPainting(
                shaders = motionShaders.orEmpty(),
                layers = motionLayerBitmaps,
                map = motionMapBitmap,
                halos = neonHalos.orEmpty(),
                elapsedSeconds = frame.seconds - (motionStart ?: frame.seconds),
            ),
        )
        val planeFilter = painters.values.firstNotNullOfOrNull { it.planeFilter(frame.seconds) }

        fun drawPlane() {
            withTransform({ scale(planeScale, planeScale, pivot = center) }) {
                drawStack(stack, painting)
            }
            drawVignette()
        }

        drawRect(Color.Black)
        if (planeFilter == null) drawPlane() else withLayer(colorFilter = planeFilter) { drawPlane() }
        drawGlare(frame)
    }
}

private class StackPainting(
    val frame: LivingPosterFrame,
    val layers: Map<String, Painter>,
    val shadows: Map<String, Painter>,
    val masks: Map<String, Painter>,
    val painters: Map<Int, EffectPainter>,
    val backdropBitmap: Bitmap?,
    val sky: SkySample,
    val motion: MotionPainting,
)

private class MotionPainting(
    val shaders: Map<String, LayerMotionShader>,
    val layers: Map<String, Bitmap?>,
    val map: Bitmap?,
    val halos: Map<String, Bitmap>,
    val elapsedSeconds: Float,
)

private fun DrawScope.drawStack(
    stack: ImmutableList<LivingPosterStackItem>,
    painting: StackPainting,
) {
    val frame = painting.frame

    stack.forEach { item ->
        val shift = item.shift.coerceIn(-MAX_LAYER_SHIFT, MAX_LAYER_SHIFT)
        translate(
            left = frame.tiltX * shift * -LAYER_TRAVEL * size.width,
            top = frame.tiltY * shift * -LAYER_TRAVEL * size.height,
        ) {
            when (item) {
                is LivingPosterStackItem.Layer -> {
                    painting.shadows[item.key]?.let { drawCastShadow(it, frame) }
                    val layer = painting.layers[item.key] ?: return@translate
                    if (!drawMotion(item.key, painting)) drawCover(layer)
                }

                is LivingPosterStackItem.Steam -> {
                    drawMotion(item.key, painting)
                }

                is LivingPosterStackItem.Effect -> {
                    val mask = painting.masks[item.key]
                    if (item.maskUrl != null && mask == null) return@translate
                    drawEffect(item.effect, mask, frame)
                }

                is LivingPosterStackItem.Painted -> {
                    drawPainted(item, painting)
                }
            }
        }
    }
}

private fun DrawScope.drawPainted(
    item: LivingPosterStackItem.Painted,
    painting: StackPainting,
) {
    val painters = item.effects
        .mapNotNull { painting.painters[it.seed] }
        .filter { it.hasContent(item.plane, painting.frame.seconds) }
    if (painters.isEmpty()) return

    val scene = EffectScene(
        frame = painting.frame,
        unit = size.width / UNIT_WIDTH,
        sources = EffectSources(
            backdrop = item.sources.backdrop?.let { painting.layers[it] },
            figures = item.sources.figures?.let { painting.layers[it] },
            backdropBitmap = painting.backdropBitmap,
            sky = painting.sky,
        ),
    )

    fun paintAll() {
        painters.forEach { painter -> with(painter) { paint(item.plane, scene) } }
    }

    if (item.isScreen) withLayer(blendMode = BlendMode.Screen) { paintAll() } else paintAll()
}

private fun DrawScope.drawMotion(
    key: String,
    painting: StackPainting,
): Boolean {
    val motion = painting.motion
    val shader = motion.shaders[key] ?: return false
    val brush = shader.brush(
        sources = MotionSources(image = motion.layers[key], field = motion.map, halo = motion.halos[key]),
        canvasSize = size,
        seconds = painting.frame.seconds,
        elapsedSeconds = motion.elapsedSeconds,
    ) ?: return false

    drawRect(brush = brush)
    return true
}

private fun DrawScope.drawCastShadow(
    shadow: Painter,
    frame: LivingPosterFrame,
) {
    translate(
        left = (frame.tiltX * -10F).dp.toPx(),
        top = (8F + frame.tiltY * -6F).dp.toPx(),
    ) {
        drawCover(shadow, alpha = 0.25F)
    }
}

private fun ImmutableList<LivingPosterStackItem>.toPainters(): Map<Int, EffectPainter> {
    return filterIsInstance<LivingPosterStackItem.Painted>()
        .flatMap { it.effects }
        .distinctBy { it.seed }
        .mapNotNull { seeded -> createEffectPainter(seeded)?.let { seeded.seed to it } }
        .toMap()
}

private val LivingPosterStackItem.motion: LayerMotion?
    get() = when (this) {
        is LivingPosterStackItem.Layer -> motion
        is LivingPosterStackItem.Steam -> motion
        is LivingPosterStackItem.Effect, is LivingPosterStackItem.Painted -> null
    }

private fun ImmutableList<LivingPosterStackItem>.toMotionShaders(): Map<String, LayerMotionShader> {
    return mapNotNull { item -> item.motion?.let(LayerMotionShader::create)?.let { item.key to it } }
        .toMap()
}

private fun ImmutableList<LivingPosterStackItem>.toNeonHalos(
    layers: Map<String, Bitmap?>,
    map: Bitmap?,
): Map<String, Bitmap> {
    if (map == null) return emptyMap()

    return filter { it.motion?.effect?.kind == LivingPosterEffect.Kind.Neon }
        .mapNotNull { item ->
            val layer = layers[item.key] ?: return@mapNotNull null
            runCatching { createNeonHalo(layer, map) }
                .onFailure { Timber.w(it, "Living poster neon halo unavailable") }
                .getOrNull()
                ?.let { item.key to it }
        }
        .toMap()
}

@Composable
private fun rememberSkySample(
    stack: ImmutableList<LivingPosterStackItem>,
    backdrop: AsyncImagePainter.State.Success?,
): State<SkySample> {
    val hasStars = remember(stack) {
        stack
            .filterIsInstance<LivingPosterStackItem.Painted>()
            .any { item -> item.effects.any { it.effect.kind == LivingPosterEffect.Kind.Twinkle } }
    }

    return produceState<SkySample>(initialValue = SkySample.Pending, backdrop, hasStars) {
        if (!hasStars) {
            value = SkySample.Sampled(luminance = null)
            return@produceState
        }
        val image = backdrop?.result?.image ?: return@produceState
        val luminance = withContext(Dispatchers.Default) { sampleLuminance(image.toBitmap()) }
        value = SkySample.Sampled(luminance)
    }
}

@Composable
private fun rememberLayerPainter(
    url: String,
    shadow: Boolean = false,
): AsyncImagePainter {
    val context = LocalContext.current
    val request = remember(url, shadow) {
        ImageRequest.Builder(context)
            .data(url)
            .size(LAYER_MAX_SIZE_PX)
            .apply { if (shadow) transformations(LivingPosterShadowTransformation()) }
            .build()
    }

    return rememberAsyncImagePainter(model = request)
}

@Stable
private class LivingPosterMotion(
    seconds: Float = 0F,
) {
    var tiltX by mutableFloatStateOf(0F)
    var tiltY by mutableFloatStateOf(0F)
    var seconds by mutableFloatStateOf(seconds)

    companion object {
        val Saver = Saver<LivingPosterMotion, Float>(
            save = { it.seconds },
            restore = { LivingPosterMotion(it) },
        )
    }
}

@Composable
private fun rememberLivingPosterMotion(tiltEnabled: Boolean): LivingPosterMotion {
    val motion = rememberSaveable(saver = LivingPosterMotion.Saver) { LivingPosterMotion() }
    val context = LocalContext.current
    val displayRotation = LocalView.current.display?.rotation ?: Surface.ROTATION_0
    val lifecycle = LocalLifecycleOwner.current.lifecycle

    LaunchedEffect(motion, lifecycle, displayRotation, tiltEnabled) {
        var elapsedMillis = (motion.seconds * 1000F).toLong()

        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            var target = Tilt()
            var springX = Spring()
            var springY = Spring()

            if (tiltEnabled) {
                launch {
                    var previousNanos: Long? = null
                    context.screenRotationRates(displayRotation).collect { rate ->
                        val seconds = (rate.timestampNanos - (previousNanos ?: rate.timestampNanos)) / 1E9F
                        previousNanos = rate.timestampNanos
                        target = target.integrate(rate, seconds.coerceAtMost(MAX_FRAME_SECONDS))
                    }
                }
            }

            var previousMillis: Long? = null
            while (true) {
                withFrameMillis { millis ->
                    val deltaMillis = millis - (previousMillis ?: millis)
                    previousMillis = millis
                    elapsedMillis += deltaMillis

                    val seconds = minOf(MAX_FRAME_SECONDS, deltaMillis / 1000F)
                    springX = springX.step(target.x, seconds, TILT_STIFFNESS, TILT_DAMPING)
                    springY = springY.step(target.y, seconds, TILT_STIFFNESS, TILT_DAMPING)

                    motion.tiltX = springX.value
                    motion.tiltY = springY.value
                    motion.seconds = elapsedMillis / 1000F
                }
            }
        }
    }

    return motion
}
