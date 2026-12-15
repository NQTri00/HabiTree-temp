package com.mamxanh.app.core.components.design.rigs

import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import org.json.JSONArray
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random
import android.graphics.Color as AndroidColor

private const val TIDE_W = 900f
private const val TIDE_CX = 450f
private const val TIDE_GY = 825f
private const val TIDE_RAD_TO_DEG = (180.0 / PI).toFloat()
private const val TIDE_TIME_SCALE = 0.5f

private data class TideBushMeta(
    val id: String,
    val nx: Float,
    val ny: Float,
    val wf: Float,
    val ax: Float,
    val ay: Float,
    val phase: Float,
    val amp: Float,
)

private data class TideJellySpec(
    val key: String,
    val u: Float,
    val v: Float,
    val hFrac: Float,
    val px: Float,
    val py: Float,
    val alpha: Float,
    val phase: Float,
    val len: Float,
)

private data class TideDripTip(
    val u: Float,
    val v: Float,
    val key: String,
    val size: Float,
)

private data class TideDripState(
    val tipIdx: Int,
    var isFall: Boolean,
    var timer: Float,
    var swellDur: Float,
    var x: Float,
    var y: Float,
    var vy: Float,
    var alpha: Float,
)

private data class TideRipple(
    var x: Float,
    var y: Float,
    var r: Float,
    var alpha: Float,
)

private data class TideOrbiter(
    val a0: Float,
    val speed: Float,
    val radScale: Float,
    val yJitter: Float,
    val key: String,
    val size: Float,
)

private data class TideMote(
    val u: Float,
    val v: Float,
    val r: Float,
    val ph: Float,
    val sp: Float,
    val blueTint: Boolean,
)

private data class TideStageCfg(
    val kind: String,
    val base: String,
    val frontBase: String? = null,
    val baseW: Float,
    val baseBot: Float,
    val shellW: Float = 0f,
    val shellX: Float = 0f,
    val shellBot: Float = 0f,
    val sproutsKey: String = "",
    val sproutsW: Float = 0f,
    val sproutsOffX: Float = 0f,
    val sproutsOffY: Float = 0f,
    val tree: String = "",
    val treeW: Float = 0f,
    val treeX: Float = 0f,
    val treeBot: Float = 0f,
    val rootFrac: Float = 0.80f,
    val crownFrac: Float = 0.48f,
    val swayMul: Float = 1f,
    val multiBush: Boolean = false,
    val jellyIndices: List<Int> = emptyList(),
    val haloAlpha: Float = 0f,
    val haloScale: Float = 1f,
    val orbiterCount: Int = 0,
    val bubbleCount: Int = 0,
    val moteCount: Int = 0,
    val dripCount: Int = 0,
    val poolX: Float = 50f,
    val poolY: Float = -56f,
    val poolRx: Float = 28f,
    val poolRy: Float = 6f,
    val mistScale: Float = 0.6f,
    val lapFoam: Float = 0f,
)

private val TIDE_JELLIES =
    listOf(
        TideJellySpec("fx_jelly_1", 0.235f, 0.485f, 0.292f, 0.4975f, 0.007f, 0.96f, 0.0f, 1.0f),
        TideJellySpec("fx_jelly_3", 0.355f, 0.460f, 0.191f, 0.4779f, 0.010f, 0.86f, 1.4f, 0.78f),
        TideJellySpec("fx_jelly_4", 0.655f, 0.480f, 0.195f, 0.4851f, 0.009f, 0.86f, 2.7f, 0.80f),
        TideJellySpec("fx_jelly_2", 0.755f, 0.480f, 0.285f, 0.3877f, 0.007f, 0.96f, 4.1f, 0.96f),
    )

private val TIDE_DRIP_TIPS =
    listOf(
        TideDripTip(0.145f, 0.565f, "fx_drop_1", 16f),
        TideDripTip(0.275f, 0.595f, "fx_drop_3", 14f),
        TideDripTip(0.405f, 0.530f, "fx_drop_3", 12f),
        TideDripTip(0.625f, 0.545f, "fx_drop_1", 13f),
        TideDripTip(0.725f, 0.575f, "fx_drop_3", 14f),
        TideDripTip(0.855f, 0.590f, "fx_drop_1", 16f),
    )

private val TIDE_STAGES =
    listOf(
        TideStageCfg(
            "shell",
            "base_s1",
            "base_s1_front",
            310f,
            TIDE_GY,
            shellW = 74f,
            shellX = TIDE_CX - 19f,
            shellBot = TIDE_GY - 67f,
            sproutsKey = "s1_shell_sprouts",
            sproutsW = 48f,
            sproutsOffX = 1f,
            sproutsOffY = 16f,
            poolX = 46f,
            poolY = -52f,
            poolRx = 26f,
            poolRy = 5.5f,
            mistScale = 0.50f,
        ),
        TideStageCfg(
            "shell",
            "base_s1",
            "base_s1_front",
            324f,
            TIDE_GY,
            shellW = 78f,
            shellX = TIDE_CX - 19f,
            shellBot = TIDE_GY - 70f,
            sproutsKey = "s2_shell_bloom",
            sproutsW = 132f,
            sproutsOffX = 2f,
            sproutsOffY = 16f,
            poolX = 48f,
            poolY = -54f,
            poolRx = 27f,
            poolRy = 5.8f,
            mistScale = 0.54f,
        ),
        TideStageCfg(
            "tree",
            "base_s1",
            "base_s1_front",
            342f,
            TIDE_GY,
            tree = "s3_root_shell_matched",
            treeW = 214f,
            treeX = TIDE_CX + 10f,
            treeBot = TIDE_GY - 52f,
            rootFrac = 0.82f,
            crownFrac = 0.44f,
            swayMul = 1.25f,
            bubbleCount = 4,
            moteCount = 4,
            poolX = 50f,
            poolY = -56f,
            poolRx = 28f,
            poolRy = 6.0f,
            mistScale = 0.58f,
        ),
        TideStageCfg(
            "tree",
            "base_s2",
            null,
            358f,
            TIDE_GY,
            tree = "s4_drift_shoot",
            treeW = 256f,
            treeX = TIDE_CX - 19f,
            treeBot = TIDE_GY - 56f,
            rootFrac = 0.82f,
            crownFrac = 0.46f,
            swayMul = 1.22f,
            bubbleCount = 4,
            moteCount = 6,
            poolX = 52f,
            poolY = -59f,
            poolRx = 31f,
            poolRy = 6.5f,
            mistScale = 0.62f,
        ),
        TideStageCfg(
            "tree",
            "base_s2",
            null,
            372f,
            TIDE_GY,
            tree = "s5_twin_coral",
            treeW = 286f,
            treeX = TIDE_CX + 4f,
            treeBot = TIDE_GY - 58f,
            rootFrac = 0.80f,
            crownFrac = 0.47f,
            swayMul = 1.18f,
            bubbleCount = 5,
            moteCount = 8,
            poolX = 54f,
            poolY = -62f,
            poolRx = 33f,
            poolRy = 6.8f,
            mistScale = 0.65f,
        ),
        TideStageCfg(
            "tree",
            "base_s2",
            null,
            385f,
            TIDE_GY,
            tree = "s2_tree",
            treeW = 334f,
            treeX = TIDE_CX - 8f,
            treeBot = TIDE_GY - 60f,
            rootFrac = 0.80f,
            crownFrac = 0.48f,
            swayMul = 1.15f,
            bubbleCount = 6,
            moteCount = 10,
            poolX = 56f,
            poolY = -64f,
            poolRx = 34f,
            poolRy = 7.0f,
            mistScale = 0.68f,
        ),
        TideStageCfg(
            "tree",
            "base_s2",
            null,
            430f,
            TIDE_GY + 2f,
            tree = "s7_full_coral",
            treeW = 368f,
            treeX = TIDE_CX - 4f,
            treeBot = TIDE_GY - 64f,
            rootFrac = 0.80f,
            crownFrac = 0.48f,
            swayMul = 1.08f,
            bubbleCount = 6,
            moteCount = 12,
            poolX = 62f,
            poolY = -70f,
            poolRx = 37f,
            poolRy = 7.2f,
            mistScale = 0.74f,
        ),
        TideStageCfg(
            "tree",
            "base_s3",
            null,
            485f,
            TIDE_GY + 4f,
            tree = "s8_awakening_tree",
            treeW = 422f,
            treeX = TIDE_CX + 4f,
            treeBot = TIDE_GY - 72f,
            rootFrac = 0.78f,
            crownFrac = 0.48f,
            swayMul = 1.04f,
            bubbleCount = 6,
            moteCount = 14,
            poolX = 82f,
            poolY = -74f,
            poolRx = 34f,
            poolRy = 6.5f,
            mistScale = 0.80f,
            lapFoam = 0.45f,
        ),
        TideStageCfg(
            "tree",
            "base_s3",
            null,
            535f,
            TIDE_GY + 5f,
            tree = "s9_growing_canopy",
            treeW = 516f,
            treeX = TIDE_CX + 4f,
            treeBot = TIDE_GY - 62f,
            rootFrac = 0.77f,
            crownFrac = 0.49f,
            swayMul = 1.02f,
            bubbleCount = 5,
            moteCount = 18,
            poolX = 90f,
            poolY = -80f,
            poolRx = 37f,
            poolRy = 6.8f,
            mistScale = 0.86f,
            lapFoam = 0.65f,
        ),
        TideStageCfg(
            "mature",
            "base_s3",
            null,
            572f,
            TIDE_GY + 6f,
            tree = "s10_young_sanctuary",
            treeW = 550f,
            treeX = TIDE_CX + 4f,
            treeBot = TIDE_GY - 82f,
            rootFrac = 0.78f,
            crownFrac = 0.50f,
            multiBush = false,
            jellyIndices = listOf(1, 2),
            haloAlpha = 0f,
            haloScale = 0.88f,
            orbiterCount = 0,
            moteCount = 20,
            dripCount = 2,
            poolX = 97f,
            poolY = -85f,
            poolRx = 39f,
            poolRy = 7.0f,
            mistScale = 0.91f,
            lapFoam = 0.80f,
        ),
        TideStageCfg(
            "mature",
            "base_s3",
            null,
            600f,
            TIDE_GY + 7f,
            tree = "s11_blooming_sanctuary",
            treeW = 638f,
            treeX = TIDE_CX + 4f,
            treeBot = TIDE_GY - 85f,
            rootFrac = 0.78f,
            crownFrac = 0.50f,
            multiBush = false,
            jellyIndices = listOf(0, 1, 2, 3),
            haloAlpha = 0.58f,
            haloScale = 0.94f,
            orbiterCount = 6,
            moteCount = 24,
            dripCount = 4,
            poolX = 102f,
            poolY = -89f,
            poolRx = 41f,
            poolRy = 7.2f,
            mistScale = 0.96f,
            lapFoam = 0.92f,
        ),
        TideStageCfg(
            "mature",
            "base_s3",
            null,
            625f,
            TIDE_GY + 8f,
            tree = "s3_bare_trunk",
            treeW = 555f,
            treeX = TIDE_CX + 4f,
            treeBot = TIDE_GY - 88f,
            rootFrac = 0.77f,
            crownFrac = 0.50f,
            multiBush = true,
            jellyIndices = listOf(0, 1, 2, 3),
            haloAlpha = 1.0f,
            haloScale = 1.0f,
            orbiterCount = 12,
            moteCount = 28,
            dripCount = 6,
            poolX = 106f,
            poolY = -92f,
            poolRx = 42f,
            poolRy = 7.5f,
            mistScale = 1.0f,
            lapFoam = 1.0f,
        ),
    )

private data class TideZoneSlice(
    val idx: Int,
    val ang: Float,
    val dx: Float,
    val dy: Float,
)

private data class TideZoneGeom(
    val nw: Float,
    val nh: Float,
    val x0: Float,
    val y0: Float,
    val rootY: Float,
    val crownY: Float,
    val sliceH: Float,
    val slices: List<TideZoneSlice>,
    val pivotX: Float,
    val pivotY: Float,
    val theta: Float,
) {
    fun applyCrown(c: android.graphics.Canvas) {
        c.translate(pivotX, pivotY)
        c.rotate(theta * TIDE_RAD_TO_DEG)
    }

    fun mapCrownPt(
        u: Float,
        v: Float,
    ): Pair<Float, Float> {
        val lx = (u - 0.5f) * nw
        val ly = v * nh - crownY
        val cs = cos(theta)
        val sn = sin(theta)
        return (pivotX + lx * cs - ly * sn) to (pivotY + lx * sn + ly * cs)
    }
}

private class TideSimulation(
    val bushes: List<TideBushMeta>,
) {
    var time = 0f
    var swayAngle = 0f
    var swayVel = 0f
    var frondAngle = 0f
    var frondVel = 0f
    val jellyAng = FloatArray(4)
    val jellyVel = FloatArray(4)
    val bushAng = FloatArray(bushes.size)
    val bushVel = FloatArray(bushes.size)
    val drips =
        TIDE_DRIP_TIPS.mapIndexed { i, tip ->
            TideDripState(
                tipIdx = i,
                isFall = i % 3 == 1,
                timer = (i * 0.72f) % 2.1f,
                swellDur = 1.85f + (i % 3) * 0.45f,
                x = TIDE_CX + (tip.u - 0.5f) * 555f,
                y = TIDE_GY - 340f + (i % 3) * 65f,
                vy = 60f + i * 18f,
                alpha = 0.92f,
            )
        }
    val ripples =
        mutableListOf(
            TideRipple(TIDE_CX + 72f, TIDE_GY - 52f, 10f, 0.65f),
            TideRipple(TIDE_CX - 130f, TIDE_GY - 28f, 18f, 0.45f),
        )
    val orbiters =
        List(12) { i ->
            TideOrbiter(
                a0 = (i / 12f) * (2f * PI.toFloat()),
                speed = 0.15f + (i % 3) * 0.035f,
                radScale = 0.94f + (i % 4) * 0.045f,
                yJitter = ((i % 5) - 2) * 5.5f,
                key = listOf("fx_drop_2", "fx_drop_4", "fx_drop_3", "fx_drop_1")[i % 4],
                size = 10f + (i % 3) * 4.5f,
            )
        }
    val motes =
        List(28) { i ->
            TideMote(
                u = 0.08f + ((i * 0.6180339f) % 0.84f),
                v = 0.05f + ((i * 0.381966f) % 0.62f),
                r = 1.8f + (i % 4) * 1.0f,
                ph = i * 1.13f,
                sp = 0.85f + (i % 5) * 0.32f,
                blueTint = i % 3 == 0,
            )
        }
    val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    val fxPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    val srcRect = Rect()
    val dstRect = RectF()

    fun triggerPoke(
        cx: Float,
        cy: Float,
        dir: Float,
        growth: Float,
    ) {
        val impulse = dir * 0.72f
        swayVel += impulse
        frondVel += impulse * 1.45f
        for (i in 0 until 4) jellyVel[i] += impulse * (0.9f + (i % 2) * 0.45f)
        for (i in bushes.indices) {
            val b = bushes[i]
            val bx = TIDE_CX + (b.nx - 0.5f) * 555f
            val by = TIDE_GY - 560f + b.ny * 500f
            val prox = max(0.25f, 1f - hypot(bx - cx, by - cy) / 360f)
            bushVel[i] += impulse * (0.75f + 1.45f * prox) * b.amp
        }
        if (growth >= 8.5f) {
            var bestIdx = -1
            var bestDist = Float.POSITIVE_INFINITY
            drips.forEachIndexed { idx, d ->
                if (!d.isFall) {
                    val dist = hypot(d.x - cx, d.y - cy)
                    if (dist < bestDist) {
                        bestDist = dist
                        bestIdx = idx
                    }
                }
            }
            if (bestIdx >= 0) {
                drips[bestIdx].isFall = true
                drips[bestIdx].vy = 25f
            }
        }
    }

    fun triggerDrag(dx: Float) {
        val imp = (dx * 0.014f).coerceIn(-0.5f, 0.5f)
        swayVel += imp
        frondVel += imp * 1.3f
        for (i in 0 until 4) jellyVel[i] += imp * 0.85f
        for (i in bushes.indices) bushVel[i] += imp * 1.25f * bushes[i].amp
    }

    fun step(
        dt: Float,
        windStrength: Float,
        growth: Float,
    ) {
        time += dt
        val wind =
            if (windStrength <= 0.001f) {
                0f
            } else {
                windStrength * (0.042f * sin(time * 1.15f) + 0.018f * sin(time * 2.35f + 1.1f) + 0.012f)
            }
        val prevVel = swayVel
        swayVel += ((wind - swayAngle) * 15f - swayVel * 3.2f) * dt
        swayAngle = (swayAngle + swayVel * dt).coerceIn(-0.20f, 0.20f)

        frondVel += ((wind * 1.45f - frondAngle) * 22f - frondVel * 3.0f) * dt
        frondAngle = (frondAngle + frondVel * dt).coerceIn(-0.26f, 0.26f)

        val treeAccNorm = (swayVel - prevVel) / max(dt, 0.004f)
        bushes.forEachIndexed { i, b ->
            val gustWave =
                sin(time * 1.75f - b.phase) * 0.030f * windStrength +
                    sin(time * 3.15f - b.phase * 1.4f) * 0.014f * windStrength
            val targetB = (wind * 0.55f + gustWave) * b.amp
            bushVel[i] += ((targetB - bushAng[i]) * 18f - bushVel[i] * 3.6f - treeAccNorm * 0.09f) * dt
            bushAng[i] = (bushAng[i] + bushVel[i] * dt).coerceIn(-0.14f, 0.14f)
        }
        TIDE_JELLIES.forEachIndexed { i, j ->
            val targetJ = wind * 1.35f + 0.032f * sin(time * 1.35f + j.phase)
            val kJ = 10.5f / j.len
            jellyVel[i] += ((targetJ - jellyAng[i]) * kJ - jellyVel[i] * 2.15f - treeAccNorm * 0.22f) * dt
            jellyAng[i] = (jellyAng[i] + jellyVel[i] * dt).coerceIn(-0.42f, 0.42f)
        }

        if (growth >= 8.5f) {
            val floorY = TIDE_GY - 34f
            for (d in drips) {
                if (!d.isFall) {
                    d.timer += dt
                    if (d.timer >= d.swellDur) {
                        d.isFall = true
                        d.vy = 18f
                        d.alpha = 1f
                    }
                } else {
                    d.vy += 420f * dt
                    d.y += d.vy * dt
                    if (d.y >= floorY) {
                        ripples.add(TideRipple(d.x, floorY + 8f, 4f, 0.92f))
                        d.isFall = false
                        d.timer = 0f
                        d.swellDur = 1.6f + Random.nextFloat() * 1.5f
                    }
                }
            }
            for (i in ripples.size - 1 downTo 0) {
                ripples[i].r += dt * 38f
                ripples[i].alpha -= dt * 1.1f
                if (ripples[i].alpha <= 0f) ripples.removeAt(i)
            }
        }
    }
}

private fun parseTideSimulation(pack: RigSpritePack): TideSimulation? =
    runCatching {
        val arr = JSONArray(pack.jsonFiles.getValue("bush_meta.json"))
        val bushes = ArrayList<TideBushMeta>(arr.length())
        arr.forEachObject { _, obj ->
            bushes.add(
                TideBushMeta(
                    id = obj.getString("id"),
                    nx = obj.optFloat("nx", 0.5f),
                    ny = obj.optFloat("ny", 0.5f),
                    wf = obj.optFloat("wf", 0.35f),
                    ax = obj.optFloat("ax", 0.5f),
                    ay = obj.optFloat("ay", 0.5f),
                    phase = obj.optFloat("phase", 0f),
                    amp = obj.optFloat("amp", 1f),
                ),
            )
        }
        TideSimulation(bushes)
    }.getOrNull()

@Composable
internal fun TideweaverRigCanvas(
    stageProgress: Float,
    windScale: Float,
    interactive: Boolean,
    modifier: Modifier,
) {
    val pack = rememberRigSpritePack("tideweaver", listOf("bush_meta.json"))
    val sim = remember(pack) { pack?.let(::parseTideSimulation) }
    if (pack == null || sim == null) {
        Box(modifier)
        return
    }

    var frameNanos by remember { mutableLongStateOf(0L) }
    var lastNanos by remember { mutableLongStateOf(0L) }
    val growth = (stageProgress - 1f).coerceIn(0f, 11f)
    val windStrength = (windScale * 0.8f).coerceIn(0f, 2f)

    LaunchedEffect(sim) {
        while (true) {
            withFrameNanos { now ->
                val rawDt = if (lastNanos == 0L) 0.016f else ((now - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.04f)
                val dt = rawDt * TIDE_TIME_SCALE
                lastNanos = now
                sim.step(dt, windStrength, growth)
                frameNanos = now
            }
        }
    }

    val gestureMod =
        if (interactive) {
            Modifier
                .pointerInput(sim) {
                    detectTapGestures { off ->
                        val scale = min(size.width, size.height) / TIDE_W
                        val ox = (size.width - TIDE_W * scale) * 0.5f
                        val oy = (size.height - TIDE_W * scale) * 0.5f
                        val cx = (off.x - ox) / scale
                        val cy = (off.y - oy) / scale
                        sim.triggerPoke(cx, cy, if (cx >= TIDE_CX) -1f else 1f, growth)
                    }
                }.pointerInput(sim) {
                    detectDragGestures { _, drag ->
                        if (abs(drag.x) > 2f) sim.triggerDrag(drag.x)
                    }
                }
        } else {
            Modifier
        }

    Canvas(modifier = modifier.fillMaxSize().then(gestureMod)) {
        val tickRead = frameNanos
        if (tickRead < 0L) return@Canvas
        val scale = min(size.width, size.height) / TIDE_W
        val ox = (size.width - TIDE_W * scale) * 0.5f
        val oy = (size.height - TIDE_W * scale) * 0.5f

        drawIntoCanvas { composeCanvas ->
            val c = composeCanvas.nativeCanvas
            c.save()
            c.translate(ox, oy)
            c.scale(scale, scale)
            val idx0 = floor(growth).toInt().coerceIn(0, 11)
            val idx1 = min(11, idx0 + 1)
            val frac = growth - idx0
            if (frac < 0.004f || idx0 == idx1) {
                drawTideStage(c, pack, sim, TIDE_STAGES[idx0], 1f, windStrength)
            } else {
                val t = smoothstep01(frac)
                drawTideStage(c, pack, sim, TIDE_STAGES[idx0], 1f - t, windStrength)
                drawTideStage(c, pack, sim, TIDE_STAGES[idx1], t, windStrength)
            }
            c.restore()
        }
    }
}

private fun drawCenteredBottom(
    c: android.graphics.Canvas,
    bmp: Bitmap,
    sim: TideSimulation,
    cx: Float,
    botY: Float,
    targetW: Float,
    alpha: Float,
    scaleX: Float = 1f,
    scaleY: Float = 1f,
): RectF {
    val sc = targetW / bmp.width
    val nw = bmp.width * sc
    val nh = bmp.height * sc
    c.save()
    c.translate(cx, botY)
    c.scale(scaleX, scaleY)
    sim.bmpPaint.setAlphaUnit(alpha)
    drawBitmapPart(c, bmp, 0, 0, bmp.width, bmp.height, -nw * 0.5f, -nh, nw, nh, sim.bmpPaint, sim.srcRect, sim.dstRect)
    c.restore()
    return RectF(cx - nw * 0.5f, botY - nh, cx + nw * 0.5f, botY)
}

private fun computeTideZone(
    bmp: Bitmap,
    cx: Float,
    botY: Float,
    targetW: Float,
    rootFrac: Float,
    crownFrac: Float,
    theta: Float,
): TideZoneGeom {
    val sc = targetW / bmp.width
    val nw = bmp.width * sc
    val nh = bmp.height * sc
    val x0 = cx - nw * 0.5f
    val y0 = botY - nh
    val rootY = nh * rootFrac
    val crownY = nh * crownFrac
    val trunkH = max(1f, rootY - crownY)
    val steps = 16
    val sliceH = trunkH / steps
    var curDx = 0f
    var curDy = 0f
    val slices = ArrayList<TideZoneSlice>(steps)
    for (i in 0 until steps) {
        val ang = theta * smoothstep01((i + 0.5f) / steps)
        curDx += sin(ang) * sliceH
        curDy += (1f - cos(ang)) * sliceH
        slices.add(TideZoneSlice(i, ang, curDx, curDy))
    }
    return TideZoneGeom(nw, nh, x0, y0, rootY, crownY, sliceH, slices, x0 + nw * 0.5f + curDx, y0 + crownY + curDy, theta)
}

private fun drawTide3ZoneBent(
    c: android.graphics.Canvas,
    bmp: Bitmap,
    sim: TideSimulation,
    cx: Float,
    botY: Float,
    targetW: Float,
    rootFrac: Float,
    crownFrac: Float,
    theta: Float,
    alpha: Float,
): TideZoneGeom {
    val g = computeTideZone(bmp, cx, botY, targetW, rootFrac, crownFrac, theta)
    val iw = bmp.width
    val ih = bmp.height
    val sRootY = (ih * rootFrac).toInt().coerceIn(0, ih)
    val sCrownY = (ih * crownFrac).toInt().coerceIn(0, ih)
    sim.bmpPaint.setAlphaUnit(alpha)

    drawBitmapPart(c, bmp, 0, sRootY, iw, ih - sRootY, g.x0, g.y0 + g.rootY, g.nw, g.nh - g.rootY, sim.bmpPaint, sim.srcRect, sim.dstRect)
    for (sl in g.slices) {
        val dy1 = g.rootY - sl.idx * g.sliceH
        val dy0 = max(g.crownY, g.rootY - (sl.idx + 1) * g.sliceH - 1.5f)
        val dh = dy1 - dy0
        if (dh <= 0.2f) continue
        val sy0 = ((dy0 / g.nh) * ih).toInt().coerceIn(0, ih - 1)
        val sh = max(1, ((dh / g.nh) * ih).toInt().coerceAtMost(ih - sy0))
        c.save()
        c.translate(g.x0 + g.nw * 0.5f + sl.dx, g.y0 + dy1 + sl.dy)
        c.rotate(sl.ang * TIDE_RAD_TO_DEG)
        drawBitmapPart(c, bmp, 0, sy0, iw, sh, -g.nw * 0.5f, -dh, g.nw, dh + 0.8f, sim.bmpPaint, sim.srcRect, sim.dstRect)
        c.restore()
    }
    c.save()
    g.applyCrown(c)
    drawBitmapPart(
        c,
        bmp,
        0,
        0,
        iw,
        min(ih, sCrownY + 3),
        -g.nw * 0.5f,
        -g.crownY,
        g.nw,
        g.crownY + 2f,
        sim.bmpPaint,
        sim.srcRect,
        sim.dstRect,
    )
    c.restore()
    return g
}

private fun drawTidePoolCaustics(
    c: android.graphics.Canvas,
    sim: TideSimulation,
    cx: Float,
    cy: Float,
    rx: Float,
    ry: Float,
    alpha: Float,
) {
    if (alpha <= 0.005f) return
    val t = sim.time
    val sh = 0.24f + 0.14f * sin(t * 2.2f)
    c.save()
    sim.fxPaint.shader = null
    sim.fxPaint.color = AndroidColor.argb(((alpha * sh) * 255f).toInt().coerceIn(0, 255), 200, 248, 255)
    sim.dstRect.set(cx - rx, cy - ry, cx + rx, cy + ry)
    c.drawOval(sim.dstRect, sim.fxPaint)

    val rp = (t * 0.45f) % 1f
    val rrx = rx * (0.25f + 0.65f * rp)
    val rry = ry * (0.25f + 0.65f * rp)
    val rcx = cx + sin(t * 0.7f) * 4f
    sim.strokePaint.color = AndroidColor.argb(((alpha * (1f - rp) * 0.55f) * 255f).toInt().coerceIn(0, 255), 230, 252, 255)
    sim.strokePaint.strokeWidth = 1.5f
    sim.dstRect.set(rcx - rrx, cy - rry, rcx + rrx, cy + rry)
    c.drawOval(sim.dstRect, sim.strokePaint)
    c.restore()
}

private fun drawTideCoastalMist(
    c: android.graphics.Canvas,
    sim: TideSimulation,
    baseX: Float,
    baseBot: Float,
    scale: Float,
    alpha: Float,
) {
    if (alpha <= 0.005f) return
    val wisps =
        arrayOf(
            floatArrayOf(-175f, -26f, 68f, 14f, 0.45f, 0f),
            floatArrayOf(155f, -22f, 74f, 15f, 0.38f, 2.1f),
            floatArrayOf(0f, -12f, 95f, 13f, 0.32f, 4.0f),
        )
    val t = sim.time
    for (m in wisps) {
        val dx = sin(t * m[4] + m[5]) * 22f * scale
        val pulse = 0.14f + 0.08f * sin(t * 0.9f + m[5])
        val px = baseX + m[0] * scale + dx
        val py = baseBot + m[1] * scale
        val rx = m[2] * scale
        val ry = m[3] * scale
        c.save()
        c.translate(px, py)
        c.scale(1f, ry / rx)
        val aInt = ((alpha * pulse) * 255f).toInt().coerceIn(0, 255)
        sim.fxPaint.shader =
            RadialGradient(
                0f,
                0f,
                max(2f, rx),
                intArrayOf(
                    AndroidColor.argb((aInt * 0.85f).toInt(), 210, 248, 255),
                    AndroidColor.argb((aInt * 0.35f).toInt(), 155, 226, 240),
                    AndroidColor.argb(0, 155, 226, 240),
                ),
                floatArrayOf(0f, 0.6f, 1f),
                Shader.TileMode.CLAMP,
            )
        c.drawCircle(0f, 0f, rx, sim.fxPaint)
        sim.fxPaint.shader = null
        c.restore()
    }
}

private fun drawTideLappingFoam(
    c: android.graphics.Canvas,
    sim: TideSimulation,
    baseX: Float,
    baseBot: Float,
    scale: Float,
    alpha: Float,
) {
    if (alpha <= 0.005f) return
    val t = sim.time
    val lap = 0.24f + 0.16f * sin(t * 2.1f)
    sim.strokePaint.color = AndroidColor.argb(((alpha * lap) * 255f).toInt().coerceIn(0, 255), 230, 253, 255)
    sim.strokePaint.strokeWidth = 2.4f
    val r1 = 48f * scale
    val cx1 = baseX - 185f * scale
    val cy1 = baseBot - 52f * scale + sin(t * 2.1f) * 2.5f
    sim.dstRect.set(cx1 - r1, cy1 - r1, cx1 + r1, cy1 + r1)
    c.drawArc(sim.dstRect, 11.5f, 66f, false, sim.strokePaint)
    val r2 = 52f * scale
    val cx2 = baseX + 195f * scale
    val cy2 = baseBot - 56f * scale + cos(t * 1.9f) * 2.5f
    sim.dstRect.set(cx2 - r2, cy2 - r2, cx2 + r2, cy2 + r2)
    c.drawArc(sim.dstRect, 100f, 66f, false, sim.strokePaint)
}

private fun drawTideFlowingHalo(
    c: android.graphics.Canvas,
    bmp: Bitmap,
    sim: TideSimulation,
    nw: Float,
    nh: Float,
    dir: Float,
    ampScale: Float,
    alpha: Float,
) {
    if (alpha <= 0.005f) return
    val slices = 44
    val iw = bmp.width
    val ih = bmp.height
    val t = sim.time
    sim.bmpPaint.setAlphaUnit(alpha)
    for (i in 0 until slices) {
        val u0 = i.toFloat() / slices
        val u1 = (i + 1).toFloat() / slices
        val sx0 = (u0 * iw).toInt().coerceIn(0, iw - 1)
        val sx1 = (u1 * iw).toInt().coerceIn(sx0 + 1, iw)
        val env =
            sin(u0 * PI.toFloat())
                .coerceAtLeast(0f)
                .toDouble()
                .pow(1.35)
                .toFloat()
        val wy = sin(u0 * PI.toFloat() * 2f - dir * t * 1.4f) * 9f * ampScale * env
        val dx = -nw * 0.5f + u0 * nw
        val dw = (u1 - u0) * nw + 0.8f
        drawBitmapPart(c, bmp, sx0, 0, sx1 - sx0, ih, dx, -nh * 0.5f + wy, dw, nh, sim.bmpPaint, sim.srcRect, sim.dstRect)
    }
}

private fun drawTideStage(
    c: android.graphics.Canvas,
    pack: RigSpritePack,
    sim: TideSimulation,
    cfg: TideStageCfg,
    alpha: Float,
    windStrength: Float,
) {
    if (alpha <= 0.005f) return
    val baseBmp = pack.bitmaps[cfg.base] ?: return
    drawCenteredBottom(c, baseBmp, sim, TIDE_CX, cfg.baseBot, cfg.baseW, alpha)
    drawTidePoolCaustics(c, sim, TIDE_CX + cfg.poolX, cfg.baseBot + cfg.poolY, cfg.poolRx, cfg.poolRy, alpha)

    if (cfg.kind == "shell") {
        val shellBmp = pack.bitmaps["s1_shell"] ?: return
        val breath = 1f + 0.010f * sin(sim.time * 1.8f)
        val shRect = drawCenteredBottom(c, shellBmp, sim, cfg.shellX, cfg.shellBot, cfg.shellW, alpha, breath, 2f - breath)
        pack.bitmaps[cfg.sproutsKey]?.let { spr ->
            val mouthX = shRect.left + shRect.width() * 0.78f
            val mouthY = shRect.top + shRect.height() * 0.34f
            drawTide3ZoneBent(
                c,
                spr,
                sim,
                mouthX + cfg.sproutsOffX,
                mouthY + cfg.sproutsOffY,
                cfg.sproutsW,
                0.90f,
                0.38f,
                sim.frondAngle,
                alpha,
            )
        }
        pack.bitmaps["s1_shell_front"]?.let { sf ->
            drawCenteredBottom(c, sf, sim, cfg.shellX, cfg.shellBot, cfg.shellW, alpha, breath, 2f - breath)
        }
        cfg.frontBase?.let { pack.bitmaps[it] }?.let { fb ->
            drawCenteredBottom(c, fb, sim, TIDE_CX, cfg.baseBot, cfg.baseW, alpha)
        }
        drawTideCoastalMist(c, sim, TIDE_CX, cfg.baseBot, cfg.mistScale, alpha * 0.75f)
        return
    }

    if (cfg.lapFoam > 0f) {
        drawTideLappingFoam(c, sim, TIDE_CX, cfg.baseBot, cfg.baseW / 625f, alpha * cfg.lapFoam)
    }

    val trunkBmp = pack.bitmaps[cfg.tree] ?: return
    if (cfg.kind == "tree") {
        val rig =
            drawTide3ZoneBent(
                c,
                trunkBmp,
                sim,
                cfg.treeX,
                cfg.treeBot,
                cfg.treeW,
                cfg.rootFrac,
                cfg.crownFrac,
                sim.swayAngle * cfg.swayMul,
                alpha,
            )
        cfg.frontBase?.let { pack.bitmaps[it] }?.let { fb -> drawCenteredBottom(c, fb, sim, TIDE_CX, cfg.baseBot, cfg.baseW, alpha) }
        for (i in 0 until cfg.moteCount) {
            val m = sim.motes[i % sim.motes.size]
            val glow = 0.25f + 0.75f * (0.5f + 0.5f * sin(sim.time * m.sp + m.ph)).pow(2f)
            val (px, py) = rig.mapCrownPt(0.14f + m.u * 0.72f, 0.06f + m.v * 0.58f)
            sim.fxPaint.shader = null
            sim.fxPaint.color =
                AndroidColor.argb(((alpha * glow * 0.72f) * 255f).toInt().coerceIn(0, 255), if (m.blueTint) 185 else 135, 240, 255)
            c.drawCircle(px, py, m.r * 1.9f, sim.fxPaint)
        }
        drawTideCoastalMist(c, sim, TIDE_CX, cfg.baseBot, cfg.mistScale, alpha * 0.78f)
        return
    }

    // Mature stages (10, 11, 12)
    val g = computeTideZone(trunkBmp, cfg.treeX, cfg.treeBot, cfg.treeW, cfg.rootFrac, cfg.crownFrac, sim.swayAngle)
    val haloWaveAmp = 0.82f + 0.42f * windStrength
    val haloBobY = sin(sim.time * 1.35f) * 4.5f
    val haloDriftX = cos(sim.time * 0.95f) * 4.0f
    val haloTilt = sin(sim.time * 1.05f) * 0.018f
    val haloPulseX = 1f + 0.014f * sin(sim.time * 1.6f)
    val haloPulseY = 0.78f * (1f + 0.018f * cos(sim.time * 1.6f))
    val haloAlpha = alpha * cfg.haloAlpha
    val haloFrontBmp = pack.bitmaps["fx_halo_front"]
    val haloBackBmp = pack.bitmaps["fx_halo_back"]
    val haloNw = 625f * cfg.haloScale
    val haloNh = if (haloFrontBmp != null) (625f * haloFrontBmp.height / haloFrontBmp.width) * cfg.haloScale else 260f

    fun drawOrbiters(isFront: Boolean) {
        if (cfg.orbiterCount <= 0 || haloAlpha <= 0.005f) return
        val rx = haloNw * 0.44f
        val ry = haloNh * 0.34f
        val ringTilt = -0.25f
        c.save()
        g.applyCrown(c)
        c.translate(haloDriftX, 0.245f * g.nh - g.crownY + haloBobY)
        c.rotate(haloTilt * TIDE_RAD_TO_DEG)
        c.scale(haloPulseX, haloPulseY)
        for (i in 0 until cfg.orbiterCount) {
            val o = sim.orbiters[i]
            val ang = o.a0 + sim.time * o.speed * (0.75f + 0.45f * windStrength)
            val s = sin(ang)
            if ((s >= 0f) != isFront) continue
            val ex = cos(ang) * rx * o.radScale
            val ey = s * ry * o.radScale + o.yJitter
            val ox = ex * cos(ringTilt) - ey * sin(ringTilt)
            val oy = ex * sin(ringTilt) + ey * cos(ringTilt)
            val dim = pack.bitmaps[o.key] ?: continue
            val sc = o.size / max(dim.width, dim.height)
            sim.bmpPaint.setAlphaUnit(haloAlpha * if (isFront) 0.92f else 0.62f)
            drawBitmapPart(
                c,
                dim,
                0,
                0,
                dim.width,
                dim.height,
                ox - dim.width * sc * 0.5f,
                oy - dim.height * sc * 0.5f,
                dim.width * sc,
                dim.height * sc,
                sim.bmpPaint,
                sim.srcRect,
                sim.dstRect,
            )
        }
        c.restore()
    }

    // 1. Back halo + back orbiters
    if (haloAlpha > 0.005f && haloBackBmp != null) {
        c.save()
        g.applyCrown(c)
        c.translate(0f, 0.235f * g.nh - g.crownY + haloBobY * 0.5f)
        drawTideFlowingHalo(c, haloBackBmp, sim, haloNw, haloNh, -1f, haloWaveAmp, haloAlpha * 0.85f)
        c.restore()
        drawOrbiters(false)
    }

    // 2. Trunk & 6-bush canopy
    if (cfg.multiBush) {
        pack.bitmaps["s3_canopy_core"]?.let { core ->
            c.save()
            g.applyCrown(c)
            sim.bmpPaint.setAlphaUnit(alpha)
            drawBitmapPart(
                c,
                core,
                0,
                0,
                core.width,
                core.height,
                -g.nw * 0.5f,
                -g.crownY,
                g.nw,
                g.nh,
                sim.bmpPaint,
                sim.srcRect,
                sim.dstRect,
            )
            c.restore()
        }
        drawTide3ZoneBent(c, trunkBmp, sim, cfg.treeX, cfg.treeBot, cfg.treeW, cfg.rootFrac, cfg.crownFrac, sim.swayAngle, alpha)
        c.save()
        g.applyCrown(c)
        sim.bmpPaint.setAlphaUnit(alpha)
        sim.bushes.forEachIndexed { idx, b ->
            val bim = pack.bitmaps[b.id] ?: return@forEachIndexed
            val bw = g.nw * b.wf
            val bh = bw * (bim.height.toFloat() / bim.width)
            c.save()
            c.translate((b.nx - 0.5f) * g.nw, b.ny * g.nh - g.crownY)
            c.rotate(sim.bushAng[idx] * TIDE_RAD_TO_DEG)
            drawBitmapPart(c, bim, 0, 0, bim.width, bim.height, -bw * b.ax, -bh * b.ay, bw, bh, sim.bmpPaint, sim.srcRect, sim.dstRect)
            c.restore()
        }
        c.restore()
    } else {
        drawTide3ZoneBent(c, trunkBmp, sim, cfg.treeX, cfg.treeBot, cfg.treeW, cfg.rootFrac, cfg.crownFrac, sim.swayAngle, alpha)
    }

    // 3. Bioluminescent jellyfish + pulsing bell aura
    for (jIdx in cfg.jellyIndices) {
        val j = TIDE_JELLIES[jIdx]
        val jim = pack.bitmaps[j.key] ?: continue
        val (hx, hy) = g.mapCrownPt(j.u, j.v)
        val jh = (g.nh * 0.825f) * j.hFrac
        val jw = jim.width * (jh / jim.height)
        val pulse = 1f + 0.036f * sin(sim.time * 2.1f + j.phase)
        val bobY = sin(sim.time * 1.45f + j.phase) * 3.8f

        c.save()
        c.translate(hx, hy)
        c.rotate(sim.jellyAng[jIdx] * TIDE_RAD_TO_DEG)
        val bellX = (0.5f - j.px) * jw
        val bellY = jh * 0.34f + bobY
        val glowR = jw * 0.78f
        val glowA = (0.20f + 0.14f * sin(sim.time * 2.1f + j.phase)) * j.alpha * alpha
        val gInt = (glowA * 255f).toInt().coerceIn(0, 255)
        sim.fxPaint.shader =
            RadialGradient(
                bellX,
                bellY,
                max(2f, glowR),
                intArrayOf(
                    AndroidColor.argb((gInt * 0.95f).toInt(), 175, 225, 255),
                    AndroidColor.argb((gInt * 0.45f).toInt(), 130, 175, 255),
                    AndroidColor.argb(0, 130, 175, 255),
                ),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP,
            )
        c.drawCircle(bellX, bellY, glowR, sim.fxPaint)
        sim.fxPaint.shader = null
        c.scale(pulse, 2f - pulse)
        sim.bmpPaint.setAlphaUnit(alpha * j.alpha)
        drawBitmapPart(c, jim, 0, 0, jim.width, jim.height, -j.px * jw, -j.py * jh + bobY, jw, jh, sim.bmpPaint, sim.srcRect, sim.dstRect)
        c.restore()
    }

    // 4. Front halo + front orbiters
    if (haloAlpha > 0.005f && haloFrontBmp != null) {
        c.save()
        g.applyCrown(c)
        c.translate(0f, 0.235f * g.nh - g.crownY + haloBobY * 0.5f)
        drawTideFlowingHalo(c, haloFrontBmp, sim, haloNw, haloNh, 1f, haloWaveAmp, haloAlpha * 0.94f)
        c.restore()
        drawOrbiters(true)
    }

    // 5. Shimmering motes, weeping drips, impact ripples, coastal mist
    for (i in 0 until cfg.moteCount) {
        val m = sim.motes[i % sim.motes.size]
        val glow = 0.22f + 0.78f * (0.5f + 0.5f * sin(sim.time * m.sp + m.ph)).pow(2f)
        val (px, py) = g.mapCrownPt(m.u + 0.015f * sin(sim.time * 0.7f + m.ph), m.v + 0.018f * cos(sim.time * 0.9f + m.ph))
        sim.fxPaint.shader = null
        sim.fxPaint.color =
            AndroidColor.argb(((alpha * glow * 0.85f) * 255f).toInt().coerceIn(0, 255), if (m.blueTint) 185 else 135, 244, 255)
        c.drawCircle(px, py, m.r * 2.1f, sim.fxPaint)
    }
    for (i in 0 until cfg.dripCount) {
        val d = sim.drips[i]
        val tip = TIDE_DRIP_TIPS[d.tipIdx]
        val dim = pack.bitmaps[tip.key] ?: continue
        val baseSc = tip.size / dim.height
        if (!d.isFall) {
            val (lx, ly) = g.mapCrownPt(tip.u, tip.v)
            d.x = lx
            d.y = ly
            val p = min(1f, d.timer / d.swellDur)
            val sw = (0.35f + 0.65f * p) * baseSc
            val sh = (0.35f + 0.78f * p) * baseSc
            sim.bmpPaint.setAlphaUnit(alpha * (0.28f + 0.68f * p))
            drawBitmapPart(
                c,
                dim,
                0,
                0,
                dim.width,
                dim.height,
                d.x - dim.width * sw * 0.5f,
                d.y,
                dim.width * sw,
                dim.height * sh,
                sim.bmpPaint,
                sim.srcRect,
                sim.dstRect,
            )
        } else {
            val sw = baseSc * 0.92f
            val sh = baseSc * 1.15f
            sim.bmpPaint.setAlphaUnit(alpha * d.alpha * 0.94f)
            drawBitmapPart(
                c,
                dim,
                0,
                0,
                dim.width,
                dim.height,
                d.x - dim.width * sw * 0.5f,
                d.y,
                dim.width * sw,
                dim.height * sh,
                sim.bmpPaint,
                sim.srcRect,
                sim.dstRect,
            )
        }
    }
    for (rp in sim.ripples) {
        sim.strokePaint.color = AndroidColor.argb(((alpha * rp.alpha * 0.72f) * 255f).toInt().coerceIn(0, 255), 216, 251, 255)
        sim.strokePaint.strokeWidth = 1.7f
        sim.dstRect.set(rp.x - rp.r, rp.y - rp.r * 0.28f, rp.x + rp.r, rp.y + rp.r * 0.28f)
        c.drawOval(sim.dstRect, sim.strokePaint)
    }
    drawTideCoastalMist(c, sim, TIDE_CX, cfg.baseBot, cfg.mistScale, alpha * 0.85f)
}
