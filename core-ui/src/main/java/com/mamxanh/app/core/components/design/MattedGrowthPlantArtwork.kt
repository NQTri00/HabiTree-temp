package com.mamxanh.app.core.components.design

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.Shader
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.LruCache
import android.view.MotionEvent
import android.view.View
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint as AndroidPaint

/**
 * Exact documented tier stage counts from `docs/economy-and-growth-balancing.md` §13 + `TreeLifecycle.kt`:
 * Common = 6 visual forms, Rare = 9 visual forms, Legendary = 12 visual forms.
 */
private val MATTED_STAGE_COUNTS: Map<String, Int> =
    mapOf(
        "aloe" to 6,
        "cactus" to 6,
        "lavender" to 6,
        "snake" to 6,
        "cherry" to 9,
        "mandarin" to 9,
        "pilea" to 9,
        "pine" to 12,
        "bamboo" to 12,
        "tideweaver" to 12,
        "crucible" to 12,
    )

private val HTML_RIG_SPECIES: Set<String> = setOf("bamboo", "tideweaver", "crucible")

private const val BITMAP_CACHE_CAPACITY = 96
private const val LAYER_CACHE_CAPACITY = 16
private const val STAGE_CROSSFADE_MS = 280
private const val DEAD_SATURATION = 0.18f
private const val CRITICAL_SATURATION = 0.55f
private const val WILTING_SATURATION = 0.78f
private const val NANOS_PER_SECOND = 1_000_000_000f
private const val GUST_SHARPNESS = 4.0
private const val WIND_BIAS = 0.25f
private const val MASK_INNER_STOP = 0.90f
private const val PIVOT_OVERLAP_SHIFT = 0.10f
private const val OUTER_CUTOUT_SCALE = 1.06f
private const val SOIL_FEATHER_FRACTION = 0.018f
private const val EARLY_BODY_POKE_WEIGHT = 0.45f
private const val COMPONENT_POKE_WEIGHT = 0.75f

private data class PreparedComponentLayer(
    val component: PlantMotionComponent,
    val bitmap: ImageBitmap,
)

private data class PreparedPlantLayers(
    val width: Int,
    val height: Int,
    val staticBase: ImageBitmap,
    val movingStem: ImageBitmap?,
    val components: List<PreparedComponentLayer>,
)

private val plantBitmapCache = LruCache<String, Bitmap>(BITMAP_CACHE_CAPACITY)
private val plantLayerCache = LruCache<String, PreparedPlantLayers>(LAYER_CACHE_CAPACITY)

fun mattedStageCountFor(species: String): Int = MATTED_STAGE_COUNTS[species] ?: 0

internal fun resolveMattedStageIndex(
    species: String,
    stage: Int,
    stages: Int,
): Int {
    val maxStage = MATTED_STAGE_COUNTS[species] ?: return 0
    if (stage <= 0) return maxStage
    val denominator = if (stages > 1) stages - 1 else maxStage - 1
    if (denominator <= 0) return maxStage
    return (((stage - 1).coerceAtLeast(0) * (maxStage - 1)) / denominator + 1)
        .coerceIn(1, maxStage)
}

val LocalPlantReviewEnabled = staticCompositionLocalOf { false }

@Composable
fun MattedGrowthPlantArtwork(
    species: String,
    stage: Int,
    stages: Int,
    modifier: Modifier,
    dead: Boolean = false,
    tint: Color? = null,
    careCue: String = "HEALTHY",
    animated: Boolean = false,
    interactive: Boolean = false,
    windScale: Float = 1f,
    stageProgress: Float? = null,
) {
    val stageIndex = resolveMattedStageIndex(species, stage, stages)
    if (stageIndex <= 0) {
        BioFallbackPlant(species, modifier, dead, tint)
        return
    }
    val context = LocalContext.current
    val inspection = LocalInspectionMode.current
    val reducedMotion =
        remember(context, inspection) {
            inspection ||
                runCatching {
                    Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
                }.getOrDefault(false)
        }
    val colorFilter =
        remember(dead, tint, careCue) {
            when {
                tint != null -> ColorFilter.tint(tint)
                dead -> ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(DEAD_SATURATION) })
                careCue.equals("CRITICAL", ignoreCase = true) ->
                    ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(CRITICAL_SATURATION) })
                careCue.equals("WILTING", ignoreCase = true) ->
                    ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(WILTING_SATURATION) })
                else -> null
            }
        }
    val targetAlpha = if (dead && tint == null) AppOpacity.VALUE_55 else AppOpacity.VALUE_1
    val useHtmlRig = species in HTML_RIG_SPECIES && animated && !dead && !reducedMotion && tint == null && !inspection
    val shouldAnimate = animated && !dead && !reducedMotion && tint == null && speciesMotionProfileFor(species) != null

    if (useHtmlRig) {
        val maxStage = MATTED_STAGE_COUNTS[species] ?: 12
        val effectiveStage = (stageProgress ?: stageIndex.toFloat()).coerceIn(1f, maxStage.toFloat())
        HtmlPlantRigArtwork(
            species = species,
            stageIndex = stageIndex,
            stageProgress = effectiveStage,
            windScale = windScale,
            interactive = interactive,
            modifier = modifier.alpha(targetAlpha),
            colorFilter = colorFilter,
        )
    } else if (reducedMotion || tint != null) {
        MattedStageBitmapImage(
            species = species,
            stageIndex = stageIndex,
            modifier = modifier.alpha(targetAlpha),
            dead = dead,
            tint = tint,
            colorFilter = colorFilter,
            animated = false,
            interactive = false,
        )
    } else {
        Crossfade(
            targetState = species to stageIndex,
            animationSpec = tween(durationMillis = STAGE_CROSSFADE_MS),
            label = "plant-stage-crossfade",
        ) { (targetSpecies, targetStage) ->
            MattedStageBitmapImage(
                species = targetSpecies,
                stageIndex = targetStage,
                modifier = modifier.alpha(targetAlpha),
                dead = dead,
                tint = tint,
                colorFilter = colorFilter,
                animated = shouldAnimate,
                interactive = interactive && shouldAnimate,
                windScale = windScale,
            )
        }
    }
}

@SuppressLint("SetJavaScriptEnabled", "ClickableViewAccessibility")
@Composable
private fun HtmlPlantRigArtwork(
    species: String,
    stageIndex: Int,
    stageProgress: Float,
    windScale: Float,
    interactive: Boolean,
    modifier: Modifier,
    colorFilter: ColorFilter?,
) {
    var rigReady by remember(species) { mutableStateOf(false) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    val latestStage = remember { mutableFloatStateOf(stageProgress) }
    val latestWind = remember { mutableFloatStateOf(windScale) }
    latestStage.floatValue = stageProgress
    latestWind.floatValue = windScale

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.apply {
                stopLoading()
                destroy()
            }
            webViewRef = null
        }
    }

    Box(modifier = modifier) {
        if (!rigReady) {
            MattedStageBitmapImage(
                species = species,
                stageIndex = stageIndex,
                modifier = Modifier.fillMaxSize(),
                dead = false,
                tint = null,
                colorFilter = colorFilter,
                animated = false,
                interactive = false,
            )
        }
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                WebView(ctx).apply {
                    setBackgroundColor(AndroidColor.TRANSPARENT)
                    setLayerType(View.LAYER_TYPE_HARDWARE, null)
                    isVerticalScrollBarEnabled = false
                    isHorizontalScrollBarEnabled = false
                    overScrollMode = View.OVER_SCROLL_NEVER
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.allowFileAccess = true
                    settings.mediaPlaybackRequiresUserGesture = false
                    webViewClient =
                        object : WebViewClient() {
                            override fun onPageFinished(
                                view: WebView?,
                                url: String?,
                            ) {
                                val st = latestStage.floatValue
                                val wd = latestWind.floatValue
                                view?.evaluateJavascript(
                                    "window.__habitreeSetState && window.__habitreeSetState($st, $wd)",
                                    null,
                                )
                                mainHandler.postDelayed({ rigReady = true }, 220L)
                            }
                        }
                    addJavascriptInterface(
                        object {
                            @JavascriptInterface
                            fun onReady() {
                                mainHandler.post { rigReady = true }
                            }
                        },
                        "HabiTreeRig",
                    )
                    setOnTouchListener { v, event ->
                        if (interactive) {
                            when (event.actionMasked) {
                                MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE ->
                                    v.parent?.requestDisallowInterceptTouchEvent(true)
                                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL ->
                                    v.parent?.requestDisallowInterceptTouchEvent(false)
                            }
                            false
                        } else {
                            false
                        }
                    }
                    tag = species
                    loadUrl(
                        "file:///android_asset/plant_rigs/$species.html?embed=1&stage=$stageProgress&wind=$windScale",
                    )
                    webViewRef = this
                }
            },
            update = { webView ->
                if (webView.tag != species) {
                    webView.tag = species
                    rigReady = false
                    webView.loadUrl(
                        "file:///android_asset/plant_rigs/$species.html?embed=1&stage=$stageProgress&wind=$windScale",
                    )
                } else {
                    webView.evaluateJavascript(
                        "window.__habitreeSetState && window.__habitreeSetState($stageProgress, $windScale)",
                        null,
                    )
                }
            },
        )
    }
}

@Composable
private fun MattedStageBitmapImage(
    species: String,
    stageIndex: Int,
    modifier: Modifier,
    dead: Boolean,
    tint: Color?,
    colorFilter: ColorFilter?,
    animated: Boolean,
    interactive: Boolean,
    windScale: Float = 1f,
) {
    val context = LocalContext.current
    val cacheKey = "$species:$stageIndex"
    val decoded: Bitmap? =
        if (LocalInspectionMode.current) {
            remember(cacheKey) {
                runCatching {
                    context.assets.open("plant_growth/$species/stage_$stageIndex.png").use { stream ->
                        BitmapFactory.decodeStream(stream)
                    }
                }.getOrNull()
            }
        } else {
            val asyncBitmap by
                produceState<Bitmap?>(initialValue = plantBitmapCache.get(cacheKey), cacheKey) {
                    val cached = plantBitmapCache.get(cacheKey)
                    if (cached != null) {
                        value = cached
                    } else {
                        val loaded =
                            withContext(Dispatchers.IO) {
                                runCatching {
                                    context.assets.open("plant_growth/$species/stage_$stageIndex.png").use { stream ->
                                        BitmapFactory.decodeStream(stream)
                                    }
                                }.getOrNull()
                            }
                        if (loaded != null) {
                            plantBitmapCache.put(cacheKey, loaded)
                        }
                        value = loaded
                    }
                }
            asyncBitmap
        }
    if (decoded == null) {
        Box(modifier)
        return
    }
    val profile = if (animated) speciesMotionProfileFor(species) else null
    val phase = if (animated) phaseMotionFor(species, stageIndex) else null
    if (profile == null || phase == null || (phase.wholeBodyAmpDeg == 0f && phase.components.isEmpty())) {
        val imageBitmap = remember(decoded) { decoded.asImageBitmap() }
        Image(
            bitmap = imageBitmap,
            contentDescription = null,
            modifier = modifier,
            contentScale = ContentScale.Fit,
            colorFilter = colorFilter,
        )
        return
    }
    val layers by
        produceState<PreparedPlantLayers?>(initialValue = plantLayerCache.get(cacheKey), cacheKey, decoded, phase) {
            val cached = plantLayerCache.get(cacheKey)
            if (cached != null) {
                value = cached
            } else {
                val sliced =
                    withContext(Dispatchers.Default) {
                        slicePlantLayers(decoded, phase)
                    }
                plantLayerCache.put(cacheKey, sliced)
                value = sliced
            }
        }
    val readyLayers = layers
    if (readyLayers == null) {
        val imageBitmap = remember(decoded) { decoded.asImageBitmap() }
        Image(
            bitmap = imageBitmap,
            contentDescription = null,
            modifier = modifier,
            contentScale = ContentScale.Fit,
            colorFilter = colorFilter,
        )
        return
    }
    MultiComponentAnimatedPlant(
        layers = readyLayers,
        profile = profile,
        phase = phase,
        modifier = modifier,
        colorFilter = colorFilter,
        interactive = interactive,
        windScale = windScale,
    )
}

@Composable
private fun MultiComponentAnimatedPlant(
    layers: PreparedPlantLayers,
    profile: SpeciesMotionProfile,
    phase: PlantPhaseMotion,
    modifier: Modifier,
    colorFilter: ColorFilter?,
    interactive: Boolean,
    windScale: Float = 1f,
) {
    var timeSec by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(profile, phase) {
        var startNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (startNanos == 0L) startNanos = frameNanos
                timeSec = (frameNanos - startNanos) / NANOS_PER_SECOND
            }
        }
    }
    val pokeAngle = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val interaction = remember { MutableInteractionSource() }
    val pokeModifier =
        if (interactive) {
            Modifier.clickable(interactionSource = interaction, indication = null) {
                scope.launch {
                    pokeAngle.snapTo(profile.pokeImpulseDeg)
                    pokeAngle.animateTo(
                        targetValue = 0f,
                        animationSpec =
                            spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessLow,
                            ),
                    )
                }
            }
        } else {
            Modifier
        }

    Canvas(modifier = modifier.then(pokeModifier)) {
        val scale = minOf(size.width / layers.width.toFloat(), size.height / layers.height.toFloat())
        val drawW = layers.width * scale
        val drawH = layers.height * scale
        val offsetX = (size.width - drawW) * 0.5f
        val offsetY = (size.height - drawH) * 0.5f
        val dstOffset = IntOffset(offsetX.roundToInt(), offsetY.roundToInt())
        val dstSize = IntSize(drawW.roundToInt().coerceAtLeast(1), drawH.roundToInt().coerceAtLeast(1))
        val poke = pokeAngle.value

        // 1. Anchored 100% static soil + trunk base (ZERO transform, ZERO sway!)
        drawImage(layers.staticBase, dstOffset = dstOffset, dstSize = dstSize, colorFilter = colorFilter)

        // 2. Early/mid moving stem above soilY (rigid rotation from soil-line pivot)
        val baseWind = coherentWindSignal(timeSec, profile) * windScale
        val bodyAngle = if (phase.wholeBodyAmpDeg > 0f) phase.wholeBodyAmpDeg * baseWind + poke * EARLY_BODY_POKE_WEIGHT else 0f
        val movingStem = layers.movingStem
        if (movingStem != null) {
            val bodyScaleY = 1f + (phase.wholeBodyBreathe - 1f) * (0.5f + 0.5f * sin(timeSec * 1.5f))
            val bodyPivot = Offset(offsetX + drawW * phase.wholeBodyPivotX, offsetY + drawH * phase.wholeBodyPivotY)
            withTransform({
                rotate(degrees = bodyAngle, pivot = bodyPivot)
                scale(scaleX = 1f, scaleY = bodyScaleY, pivot = bodyPivot)
            }) {
                drawImage(movingStem, dstOffset = dstOffset, dstSize = dstSize, colorFilter = colorFilter)
            }
        }

        // 3. Pre-masked independent branch/leaf/flower components (strictly above soilY, zero soil bleed!)
        val pokeWeight = if (phase.wholeBodyAmpDeg > 0f) 0.35f else COMPONENT_POKE_WEIGHT
        layers.components.forEach { layer ->
            val comp = layer.component
            val compWind = coherentWindSignal((timeSec - comp.lagSeconds).coerceAtLeast(0f), profile) * windScale
            val compAngle = bodyAngle + comp.ampDeg * compWind + poke * pokeWeight
            val compScaleY = 1f + (comp.breatheScale - 1f) * (0.5f + 0.5f * sin((timeSec - comp.lagSeconds) * 1.5f))
            val compPivot = Offset(offsetX + drawW * comp.pivotX, offsetY + drawH * comp.pivotY)
            withTransform({
                rotate(degrees = compAngle, pivot = compPivot)
                scale(scaleX = 1f, scaleY = compScaleY, pivot = compPivot)
            }) {
                drawImage(layer.bitmap, dstOffset = dstOffset, dstSize = dstSize, colorFilter = colorFilter)
            }
        }
    }
}

private fun slicePlantLayers(
    source: Bitmap,
    phase: PlantPhaseMotion,
): PreparedPlantLayers {
    val w = source.width
    val h = source.height
    val soilY = h * phase.soilY
    val feather = h * SOIL_FEATHER_FRACTION
    val dstOut = PorterDuffXfermode(PorterDuff.Mode.DST_OUT)
    val srcIn = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)

    fun eraseAboveSoil(canvas: AndroidCanvas) {
        val paint =
            AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                xfermode = dstOut
                shader =
                    LinearGradient(
                        0f,
                        soilY - feather,
                        0f,
                        soilY + feather,
                        AndroidColor.BLACK,
                        AndroidColor.TRANSPARENT,
                        Shader.TileMode.CLAMP,
                    )
            }
        canvas.drawRect(0f, 0f, w.toFloat(), soilY + feather, paint)
    }

    fun eraseBelowSoil(canvas: AndroidCanvas) {
        val paint =
            AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                xfermode = dstOut
                shader =
                    LinearGradient(
                        0f,
                        soilY - feather,
                        0f,
                        soilY + feather,
                        AndroidColor.TRANSPARENT,
                        AndroidColor.BLACK,
                        Shader.TileMode.CLAMP,
                    )
            }
        canvas.drawRect(0f, soilY - feather, w.toFloat(), h.toFloat(), paint)
    }

    fun ellipsePaint(
        cx: Float,
        cy: Float,
        rx: Float,
        ry: Float,
        mode: PorterDuffXfermode?,
    ): AndroidPaint {
        val grad =
            RadialGradient(
                0f,
                0f,
                1f,
                intArrayOf(AndroidColor.BLACK, AndroidColor.BLACK, AndroidColor.TRANSPARENT),
                floatArrayOf(0f, MASK_INNER_STOP, 1f),
                Shader.TileMode.CLAMP,
            )
        val matrix =
            Matrix().apply {
                postScale(rx.coerceAtLeast(1f), ry.coerceAtLeast(1f))
                postTranslate(cx, cy)
            }
        grad.setLocalMatrix(matrix)
        return AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            shader = grad
            xfermode = mode
        }
    }

    fun pivotBiasedCutoutPaint(
        comp: PlantMotionComponent,
        mode: PorterDuffXfermode,
    ): AndroidPaint {
        // Shift cutout slightly away from pivot while expanding outer edge past tips:
        // => ZERO detached static leaf/flower/bud ghosts in staticBase AND seamless trunk-joint overlap!
        val cx = (comp.centerX + (comp.centerX - comp.pivotX) * PIVOT_OVERLAP_SHIFT) * w
        val cy = (comp.centerY + (comp.centerY - comp.pivotY) * PIVOT_OVERLAP_SHIFT) * h
        val rx = w * comp.radiusX * OUTER_CUTOUT_SCALE
        val ry = h * comp.radiusY * OUTER_CUTOUT_SCALE
        return ellipsePaint(cx, cy, rx, ry, mode)
    }

    // 1. Static base (soil + anchored trunk + cactus green body; pivot-biased cutout => ZERO ghosts & ZERO splits!)
    val baseBmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val baseCanvas = AndroidCanvas(baseBmp)
    baseCanvas.drawBitmap(source, 0f, 0f, null)
    if (phase.wholeBodyAmpDeg > 0f) {
        eraseAboveSoil(baseCanvas)
    } else {
        phase.components.forEach { comp ->
            baseCanvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), pivotBiasedCutoutPaint(comp, dstOut))
        }
    }

    // 2. Early moving stem above soilY (optional)
    val stemBmp =
        if (phase.wholeBodyAmpDeg > 0f) {
            Bitmap
                .createBitmap(w, h, Bitmap.Config.ARGB_8888)
                .also { bmp ->
                    val c = AndroidCanvas(bmp)
                    c.drawBitmap(source, 0f, 0f, null)
                    eraseBelowSoil(c)
                    phase.components.forEach { comp ->
                        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), pivotBiasedCutoutPaint(comp, dstOut))
                    }
                }.asImageBitmap()
        } else {
            null
        }

    // 3. Pre-masked independent components (SRC_IN onto fresh transparent alpha mask => ZERO pixels outside ellipse or below soilY!)
    val compLayers =
        phase.components.map { comp ->
            val compBmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val c = AndroidCanvas(compBmp)
            c.drawRect(
                0f,
                0f,
                w.toFloat(),
                h.toFloat(),
                ellipsePaint(w * comp.centerX, h * comp.centerY, w * comp.radiusX, h * comp.radiusY, null),
            )
            eraseBelowSoil(c)
            val srcInPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply { xfermode = srcIn }
            c.drawBitmap(source, 0f, 0f, srcInPaint)
            PreparedComponentLayer(comp, compBmp.asImageBitmap())
        }

    return PreparedPlantLayers(
        width = w,
        height = h,
        staticBase = baseBmp.asImageBitmap(),
        movingStem = stemBmp,
        components = compLayers,
    )
}

/**
 * Asymmetric coherent breeze + passing gust signal in roughly [-0.6, +1.6].
 * All components sample this same signal with small lag offsets (<= 0.24s) so branches
 * ripple naturally in the same wind direction and never fight oppositely.
 */
private fun coherentWindSignal(
    timeSec: Float,
    profile: SpeciesMotionProfile,
): Float {
    val breezeAngle = (timeSec / profile.breezePeriodSec) * (2.0 * PI)
    val breeze = sin(breezeAngle).toFloat() * 0.75f + WIND_BIAS
    val gustPhase = ((timeSec % profile.gustPeriodSec) / profile.gustPeriodSec).toDouble()
    val gust = sin(gustPhase * PI).coerceAtLeast(0.0).pow(GUST_SHARPNESS).toFloat() * profile.gustAmpFactor
    return breeze + gust
}

@Preview(showBackground = true)
@Composable
private fun MattedGrowthPlantArtworkPreview() {
    Row {
        Box(Modifier.size(AppDimensions.Dp80)) {
            MattedGrowthPlantArtwork(species = "aloe", stage = 6, stages = 6, modifier = Modifier.size(AppDimensions.Dp80))
        }
        Box(Modifier.size(AppDimensions.Dp80)) {
            MattedGrowthPlantArtwork(species = "cherry", stage = 9, stages = 9, modifier = Modifier.size(AppDimensions.Dp80))
        }
        Box(Modifier.size(AppDimensions.Dp80)) {
            MattedGrowthPlantArtwork(species = "pine", stage = 12, stages = 12, modifier = Modifier.size(AppDimensions.Dp80))
        }
    }
}
