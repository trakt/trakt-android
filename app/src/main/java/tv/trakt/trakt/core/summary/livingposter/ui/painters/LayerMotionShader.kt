package tv.trakt.trakt.core.summary.livingposter.ui.painters

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ShaderBrush
import androidx.core.graphics.createBitmap
import timber.log.Timber
import tv.trakt.trakt.common.model.livingposter.LivingPosterEffect.Kind
import tv.trakt.trakt.core.summary.livingposter.model.LayerMotion
import tv.trakt.trakt.core.summary.livingposter.ui.parseHexColor

private const val RAMP_SECONDS = 1.5F
private const val PERCENT = 100F

private val lightTint = floatArrayOf(0.78F, 1F, 0.62F)
private val steamTint = floatArrayOf(0.55F, 0.64F, 0.74F)

private const val LAYER_MOTION_AGSL = """
uniform shader layerImage;
uniform shader motionField;
uniform shader halo;
uniform float2 canvasSize;
uniform float2 fit;
uniform float2 imageSize;
uniform float2 fieldSize;
uniform float2 haloSize;
uniform float t;
uniform float amt;
uniform float mode;
uniform float2 glow;
uniform float3 tint;

float hash(float2 p) {
    return fract(sin(dot(p, float2(127.1, 311.7))) * 43758.5453);
}

float noise(float2 p) {
    float2 i = floor(p);
    float2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(
        mix(hash(i), hash(i + float2(1.0, 0.0)), f.x),
        mix(hash(i + float2(0.0, 1.0)), hash(i + float2(1.0, 1.0)), f.x),
        f.y
    );
}

float fbm(float2 p) {
    float v = 0.0;
    float a = 0.5;
    for (int i = 0; i < 4; i++) {
        v += a * noise(p);
        p *= 2.03;
        a *= 0.5;
    }
    return v;
}

float square(float x) {
    return x * x;
}

float4 sampleField(float2 uv) {
    float4 v = float4(motionField.eval(uv * fieldSize));
    return v.a > 0.0 ? float4(v.rgb / v.a, v.a) : float4(0.0);
}

half4 main(float2 position) {
    float2 uv = (position / canvasSize - 0.5) * fit + 0.5;
    float2 u = uv;
    float w = sampleField(uv).r;

    if (mode > 4.5 && mode < 5.5) {
        float y = u.y + t * 0.05;
        float bend = fbm(float2(u.x * 3.0, y * 4.0)) * 2.2 + sin(y * 14.0 + u.x * 4.0) * 0.25;
        float ribbon = pow(0.5 + 0.5 * sin(u.x * 22.0 + bend * 6.0), 2.5);
        float puffs = smoothstep(0.3, 0.6, fbm(float2(u.x * 4.0, y * 6.0)));
        float a = clamp(ribbon * puffs * sqrt(w) * amt * 1.1, 0.0, 0.75);
        return half4(float4(tint * a, a));
    }

    if (mode > 0.5 && mode < 1.5) {
        float ph = u.x * 22.0 - t * 3.0 + sin(u.y * 14.0 + t * 0.9) * 1.2;
        float gust = 0.65 + 0.35 * sin(t * 0.45) + 0.15 * sin(t * 1.7);
        u -= float2(0.35 * sin(ph * 0.6 + t * 1.3), sin(ph)) * w * gust * amt * 0.012;
    }

    float slope = 0.0;
    if (mode > 1.5 && mode < 2.5) {
        float2 g = float2(0.0);
        g += float2(0.9, 0.4) * cos(dot(u, float2(0.9, 0.4) * 38.0) - t * 1.6);
        g += float2(-0.5, 0.85) * cos(dot(u, float2(-0.5, 0.85) * 52.0) - t * 2.1);
        g += float2(0.2, -1.0) * 0.6 * cos(dot(u, float2(0.2, -1.0) * 71.0) - t * 2.7);
        g += float2(-0.95, -0.3) * 0.4 * cos(dot(u, float2(-0.95, -0.3) * 97.0) - t * 3.3);
        u += g * w * amt * 0.0016;
        slope = g.y * 0.6 + g.x * 0.3;
    }

    float4 premultiplied = float4(layerImage.eval(u * imageSize));
    float alpha = premultiplied.a;
    float3 c = alpha > 0.0 ? premultiplied.rgb / alpha : float3(0.0);
    float l = dot(c, float3(0.3, 0.59, 0.11));
    float3 spill = float3(0.0);

    if (mode > 1.5 && mode < 2.5) {
        c *= 1.0 + w * amt * slope * 0.035;
    }

    if (mode > 3.5 && mode < 4.5) {
        float4 m = sampleField(uv);
        float signId = m.g;
        float slot = floor(t / 2.6 + signId * 7.0);
        float fire = step(0.62, hash(float2(slot, signId * 91.0))) * step(0.02, signId);
        float phase = fract(t / 2.6 + signId * 7.0) * 2.6;
        float stutter = step(0.5, hash(float2(floor(phase * 11.0), slot + signId * 13.0)));
        float off = fire * step(phase, 0.55) * stutter;
        float hum = 0.97 + 0.03 * noise(float2(t * 7.0, signId * 40.0));
        float3 lit = c * hum * 1.08;
        float3 dead = mix(c * 0.42, float3(l * 0.42), 0.35);
        c *= 1.0 - off * 0.45 * m.b * amt;
        c = mix(c, mix(lit, dead, off), clamp(m.r * amt, 0.0, 1.0));
        float swell = 0.78 + 0.22 * sin(t * 1.3 + signId * 6.0);
        float3 light = float3(halo.eval(uv * haloSize).rgb);
        spill = light * smoothstep(0.0, 0.3, m.b) * swell * hum * (1.0 - off) * amt;
    }

    if (mode > 5.5 && mode < 6.5) {
        float pulse = 0.5 + 0.5 * sin(t * 2.2);
        float crack = pow(noise(u * 40.0 + float2(t * 3.0, -t * 2.0)), 6.0) * 4.0;
        c += w * amt * (0.22 * pulse + crack * 0.45) * float3(1.0, 0.86, 0.62);
    }

    if (mode > 6.5) {
        float s = dot(u, float2(0.6, 0.8));
        float b1 = exp(-square((s - (fract(t * 0.06) * 2.0 - 0.4)) / 0.10));
        float b2 = 0.55 * exp(-square((s - (fract(t * 0.06 + 0.5) * 2.0 - 0.4)) / 0.18));
        float breath = 0.5 + 0.5 * sin(t * 1.4);
        float g = exp(-length((u - glow) * float2(1.0, 1.5)) * 6.0) * (0.1 + 0.9 * breath + 0.08 * sin(t * 5.3));
        float bright = smoothstep(0.2, 0.7, l);
        c *= 1.0 - amt * 0.26 * bright * (1.0 - breath) * (1.0 - clamp(b1 + b2, 0.0, 1.0));
        c += amt * ((b1 + b2) * bright * 0.7 + g * 0.75) * tint * (0.4 + l);
    }

    float3 surface = clamp(c, 0.0, 1.0) * alpha;
    float coverage = mix(alpha, 1.0, max(spill.r, max(spill.g, spill.b)));
    return half4(float4(surface + spill * (1.0 - surface), coverage));
}
"""

/** [image] is the layer being moved, [field] the poster's motion map, [halo] a neon sign's spill. */
internal class MotionSources(
    val image: Bitmap?,
    val field: Bitmap?,
    val halo: Bitmap? = null,
)

/**
 * Moves one poster layer, or draws the steam plane, with a single shader pass. Mapped motion
 * reads where and how strongly to move from the motion map; without it nothing is drawn, so the
 * still layer shows instead.
 */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
internal class LayerMotionShader(
    private val motion: LayerMotion,
) {
    private val shader = RuntimeShader(LAYER_MOTION_AGSL)
    private val amount = intensityScale(motion.effect.intensity)
    private val bitmapShaders = mutableMapOf<String, Pair<Bitmap, BitmapShader>>()
    private val noHalo = createBitmap(1, 1).apply { eraseColor(android.graphics.Color.BLACK) }

    init {
        val tint = when (motion.effect.kind) {
            Kind.Steam -> {
                steamTint
            }
            else -> {
                motion.effect.color
                    ?.let(::parseHexColor)
                    ?.let { floatArrayOf(it.red, it.green, it.blue) }
                    ?: lightTint
            }
        }

        shader.setFloatUniform("mode", motion.effect.kind.toMode())
        shader.setFloatUniform("tint", tint)
        shader.setFloatUniform(
            "glow",
            (motion.effect.at?.x ?: 0F) / PERCENT,
            (motion.effect.at?.y ?: 0F) / PERCENT,
        )
    }

    /** A brush for [canvasSize], or null when a mapped motion has no map to read. */
    fun brush(
        sources: MotionSources,
        canvasSize: Size,
        seconds: Float,
        elapsedSeconds: Float,
    ): Brush? {
        if (motion.effect.isMappedMotion && sources.field == null) return null

        val image = sources.image ?: sources.field ?: return null
        val field = sources.field ?: image
        val halo = sources.halo ?: noHalo

        shader.setInputShader("layerImage", bitmapShader("layerImage", image))
        shader.setInputShader("motionField", bitmapShader("motionField", field))
        shader.setInputShader("halo", bitmapShader("halo", halo))
        shader.setFloatUniform("canvasSize", canvasSize.width, canvasSize.height)
        shader.setFloatUniform("fit", coverFit(image, canvasSize))
        shader.setFloatUniform("imageSize", image.width.toFloat(), image.height.toFloat())
        shader.setFloatUniform("fieldSize", field.width.toFloat(), field.height.toFloat())
        shader.setFloatUniform("haloSize", halo.width.toFloat(), halo.height.toFloat())
        shader.setFloatUniform("t", seconds)
        shader.setFloatUniform("amt", amount * smoothstep(0F, RAMP_SECONDS, elapsedSeconds))

        return ShaderBrush(shader)
    }

    private fun bitmapShader(
        name: String,
        bitmap: Bitmap,
    ): BitmapShader {
        bitmapShaders[name]
            ?.takeIf { (cached, _) -> cached === bitmap }
            ?.let { (_, cached) -> return cached }

        return BitmapShader(bitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
            .apply { filterMode = BitmapShader.FILTER_MODE_LINEAR }
            .also { bitmapShaders[name] = bitmap to it }
    }

    companion object {
        /** Null below Android 13 or when the shader fails to compile, so the still poster shows. */
        fun create(motion: LayerMotion): LayerMotionShader? {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return null

            return runCatching { LayerMotionShader(motion) }
                .onFailure { Timber.w(it, "Living poster motion shader unavailable") }
                .getOrNull()
        }
    }
}

// The share of the image visible per axis when it covers `canvasSize`, centred.
private fun coverFit(
    image: Bitmap,
    canvasSize: Size,
): FloatArray {
    if (image.width <= 0 || image.height <= 0) return floatArrayOf(1F, 1F)
    if (canvasSize.width <= 0F || canvasSize.height <= 0F) return floatArrayOf(1F, 1F)

    val scale = maxOf(canvasSize.width / image.width, canvasSize.height / image.height)

    return floatArrayOf(
        canvasSize.width / (image.width * scale),
        canvasSize.height / (image.height * scale),
    )
}

private fun Kind.toMode(): Float {
    return when (this) {
        Kind.Wind -> 1F
        Kind.Water -> 2F
        Kind.Neon -> 4F
        Kind.Steam -> 5F
        Kind.Energy -> 6F
        Kind.Light -> 7F
        Kind.Embers, Kind.Rain, Kind.Lightning, Kind.Twinkle, Kind.Fog, Kind.Haze, Kind.Snow,
        Kind.Fireflies, Kind.Dust, Kind.Flicker, Kind.Glow, Kind.Bulbs, Kind.Flare, Kind.Shimmer,
        Kind.Foil,
        -> 0F
    }
}
