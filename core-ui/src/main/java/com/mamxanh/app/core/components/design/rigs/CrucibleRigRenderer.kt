package com.mamxanh.app.core.components.design.rigs

import android.graphics.Bitmap
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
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
import org.json.JSONObject
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.math.sin
import kotlin.random.Random
import android.graphics.Color as AndroidColor

private const val CRUC_W = 900f
private const val CRUC_RAD_TO_DEG = (180.0 / PI).toFloat()
private const val CRUC_TIME_SCALE = 0.5f
private const val CRUC_BLINK_PERIOD_REAL_SEC = 3.0f
private const val CRUC_BLINK_WINDOW_REAL_SEC = 0.75f

private data class CrucBushSpec(
    val key: String,
    val nx: Float,
    val ny: Float,
    val wf: Float,
    val ax: Float,
    val ay: Float,
    val k: Float,
    val d: Float,
    val ph: Float,
    val wamp: Float,
    val side: Float,
)

private data class CrucIntStage(
    val key: String,
    val cx: Float,
    val bottomY: Float,
    val w: Float,
    val rootFrac: Float,
    val crownFrac: Float,
    val cnx: Float,
    val cny: Float,
    val crRad: Float,
    val bendMul: Float,
    val lavaW: Float,
    val smokeA: Float,
    val smokeW: Float,
    val dualSpark: Boolean,
)

private data class CrucCrownXf(
    val pivotX: Float,
    val crownY: Float,
    val dx: Float,
    val dy: Float,
    val theta: Float,
)

private data class CrucSpring(
    var a: Float = 0f,
    var v: Float = 0f,
    val k: Float,
    val d: Float,
    val ph: Float,
    val wamp: Float = 1f,
)

private data class CrucEmber(
    var x: Float,
    var y: Float,
    var px: Float,
    var py: Float,
    var vx: Float,
    var vy: Float,
    val r: Float,
    var life: Float,
    val maxLife: Float,
)

private data class CrucMote(
    var x: Float,
    var y: Float,
    val vx: Float,
    val vy: Float,
    val r: Float,
    var life: Float,
    val maxLife: Float,
    val phase: Float,
)

private data class CrucVineSpec(
    val key: String,
    val nx: Float,
    val ny: Float,
    val w: Float,
    val ax: Float,
    val ay: Float,
)

private data class CrucCrystalSpec(
    val key: String,
    val x: Float,
    val y: Float,
    val w: Float,
    val phase: Float,
)

private data class CrucLeafSpec(
    val key: String,
    val nx: Float,
    val ny: Float,
    val w: Float,
    val ax: Float,
    val ay: Float,
    val ph: Float,
    val fxOff: Float,
    val fyOff: Float,
)

private val CRUC_S3_BUSHES =
    listOf(
        CrucBushSpec("s3_bush_bl", 0.2800f, 0.7400f, 0.3871f, 0.7136f, 0.8003f, 21.0f, 3.8f, 0.00f, 1.15f, -1.0f),
        CrucBushSpec("s3_bush_br", 0.7200f, 0.7300f, 0.3871f, 0.2864f, 0.7773f, 22.5f, 3.9f, 2.20f, 1.15f, 1.0f),
        CrucBushSpec("s3_bush_ul", 0.3600f, 0.5500f, 0.3815f, 0.7553f, 0.9721f, 24.0f, 4.0f, 0.55f, 1.05f, -0.7f),
        CrucBushSpec("s3_bush_ur", 0.6500f, 0.5400f, 0.4104f, 0.2518f, 0.9506f, 23.0f, 4.0f, 1.75f, 1.05f, 0.7f),
        CrucBushSpec("s3_bush_top", 0.5200f, 0.4000f, 0.5690f, 0.5351f, 0.9239f, 26.0f, 4.2f, 1.15f, 0.98f, 0.0f),
        CrucBushSpec("s3_bush_fl", 0.4500f, 0.5200f, 0.3545f, 0.7379f, 0.8703f, 27.5f, 4.3f, 0.85f, 0.95f, -0.35f),
        CrucBushSpec("s3_bush_fr", 0.5700f, 0.4900f, 0.3741f, 0.3018f, 0.7856f, 25.5f, 4.2f, 1.50f, 0.95f, 0.35f),
    )

private val CRUC_INT_STAGES =
    mapOf(
        3 to CrucIntStage("s03_root_embrace", 450f, 798f, 388f, 0.65f, 0.46f, 0.52f, 0.61f, 66f, 1.15f, 150f, 0.42f, 90f, false),
        4 to CrucIntStage("s04_lifting_cradle", 450f, 800f, 485f, 0.64f, 0.46f, 0.53f, 0.45f, 72f, 1.12f, 162f, 0.44f, 96f, false),
        6 to CrucIntStage("s06_spreading_roots", 450f, 808f, 398f, 0.72f, 0.54f, 0.525f, 0.46f, 86f, 1.05f, 185f, 0.50f, 108f, true),
        7 to CrucIntStage("s07_tri_sapling", 450f, 810f, 408f, 0.74f, 0.56f, 0.535f, 0.56f, 94f, 1.02f, 198f, 0.54f, 114f, true),
        8 to CrucIntStage("s08_branching_sapling", 450f, 812f, 430f, 0.74f, 0.56f, 0.54f, 0.51f, 104f, 1.00f, 208f, 0.57f, 118f, true),
    )

private class CrucRigData(
    val s1BaseCx: Float,
    val s1BaseBot: Float,
    val s1BaseW: Float,
    val s1CrCx: Float,
    val s1CrCy: Float,
    val s1CrW: Float,
    val s1SpX: Float,
    val s1SpY: Float,
    val s1SpW: Float,
    val s1SpAx: Float,
    val s1SpAy: Float,
    val s2BaseCx: Float,
    val s2BaseBot: Float,
    val s2BaseW: Float,
    val s2TrCx: Float,
    val s2TrBot: Float,
    val s2TrW: Float,
    val s2TrRoot: Float,
    val s2TrCrown: Float,
    val s2CrNx: Float,
    val s2CrNy: Float,
    val s2CrW: Float,
    val s2Leaves: List<CrucLeafSpec>,
    val s3BaseCx: Float,
    val s3BaseBot: Float,
    val s3BaseW: Float,
    val s3TrCx: Float,
    val s3TrBot: Float,
    val s3TrW: Float,
    val s3TrRoot: Float,
    val s3TrCrown: Float,
    val s3CpNx: Float,
    val s3CpNy: Float,
    val s3CpW: Float,
    val s3CpAx: Float,
    val s3CpAy: Float,
    val s3RingNx: Float,
    val s3RingNy: Float,
    val s3RingRx: Float,
    val s3RingRy: Float,
    val s3RingTilt: Float,
    val s3RingThick: Float,
    val s3OrbW: Float,
    val s3Vines: List<CrucVineSpec>,
    val s3Crystals: List<CrucCrystalSpec>,
)

private class CrucSimulation(
    val rig: CrucRigData,
) {
    var time = 0f
    var s1Angle = 0f
    var s1Vel = 0f
    var trunkAngle = 0f
    var trunkVel = 0f
    val vines =
        listOf(
            CrucSpring(k = 16f, d = 2.6f, ph = 0.2f),
            CrucSpring(k = 14f, d = 2.4f, ph = 1.4f),
            CrucSpring(k = 15f, d = 2.5f, ph = 2.5f),
            CrucSpring(k = 17f, d = 2.7f, ph = 3.7f),
        )
    val bushes = CRUC_S3_BUSHES.map { CrucSpring(k = it.k, d = it.d, ph = it.ph, wamp = it.wamp) }
    val embers = ArrayList<CrucEmber>()
    val motes = ArrayList<CrucMote>()
    val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    val addPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD) }
    val addStrokePaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD)
        }
    val srcRect = Rect()
    val dstRect = RectF()
    val fxPath = Path()

    init {
        repeat(12) {
            spawnEmber(450f, 680f, false)
            embers.last().life = Random.nextFloat() * 1.5f
        }
        repeat(32) { spawnMote() }
    }

    fun spawnEmber(
        x: Float,
        y: Float,
        burst: Boolean,
    ) {
        embers.add(
            CrucEmber(
                x = x + (Random.nextFloat() - 0.5f) * (if (burst) 65f else 240f),
                y = y + (Random.nextFloat() - 0.5f) * (if (burst) 45f else 80f),
                px = x,
                py = y,
                vx = (Random.nextFloat() - 0.5f) * (if (burst) 135f else 24f),
                vy = -(36f + Random.nextFloat() * (if (burst) 130f else 62f)),
                r = 1.7f + Random.nextFloat() * (if (burst) 3.0f else 2.3f),
                life = 0f,
                maxLife = 1.5f + Random.nextFloat() * 2.2f,
            ),
        )
    }

    fun spawnMote() {
        motes.add(
            CrucMote(
                x = 195f + Random.nextFloat() * 510f,
                y = 120f + Random.nextFloat() * 440f,
                vx = (Random.nextFloat() - 0.5f) * 16f,
                vy = -(6f + Random.nextFloat() * 14f),
                r = 1.5f + Random.nextFloat() * 2.4f,
                life = Random.nextFloat() * 2.5f,
                maxLife = 3.0f + Random.nextFloat() * 3.0f,
                phase = Random.nextFloat() * (2f * PI.toFloat()),
            ),
        )
    }

    fun computeWind(
        t: Float,
        windStrength: Float,
    ): Float = (sin(t * 1.15f) * 0.65f + sin(t * 2.15f + 0.8f) * 0.35f) * windStrength * 0.085f

    fun triggerPoke(
        dir: Float,
        x: Float,
        y: Float,
    ) {
        s1Vel += dir * 1.25f
        trunkVel += dir * 0.85f
        vines.forEachIndexed { idx, v -> v.v += dir * (1.15f + (idx % 2) * 0.35f) }
        bushes.forEachIndexed { idx, b -> b.v += dir * (0.75f + (idx % 3) * 0.22f) }
        repeat(10) { spawnEmber(x, y, true) }
    }

    fun step(
        dt: Float,
        windStrength: Float,
        stage: Float,
    ) {
        time += dt
        val wind = computeWind(time, windStrength)
        s1Vel += ((wind * 1.55f - s1Angle) * 28f - s1Vel * 3.4f) * dt
        s1Angle = (s1Angle + s1Vel * dt).coerceIn(-0.32f, 0.32f)

        val prevA = trunkAngle
        trunkVel += ((wind - trunkAngle) * 18.5f - trunkVel * 3.2f) * dt
        trunkAngle = (trunkAngle + trunkVel * dt).coerceIn(-0.22f, 0.22f)
        val parentAngVel = (trunkAngle - prevA) / max(0.001f, dt)

        for (v in vines) {
            val target = wind * 1.35f + sin(time * 1.55f + v.ph) * 0.045f * (0.4f + windStrength)
            v.v += ((target - v.a) * v.k - v.v * v.d - parentAngVel * 0.65f) * dt
            v.a = (v.a + v.v * dt).coerceIn(-0.48f, 0.48f)
        }
        for (b in bushes) {
            val waveWind = computeWind(time - b.ph * 0.28f, windStrength) * b.wamp
            val rustle =
                (sin(time * 2.15f + b.ph * 1.7f) * 0.028f + sin(time * 3.7f + b.ph * 2.9f) * 0.012f) * (0.35f + windStrength * 0.85f)
            val target = waveWind * 0.85f + rustle
            b.v += ((target - b.a) * b.k - b.v * b.d - parentAngVel * 0.35f) * dt
            b.a = (b.a + b.v * dt).coerceIn(-0.11f, 0.11f)
        }

        val prog = ((stage - 1f) / 11f).coerceIn(0f, 1f)
        val stageScale = 0.16f + 0.84f * prog.toDouble().pow(1.15).toFloat()
        val targetEmbers = max(8, (64f * stageScale).roundToInt())
        if (Random.nextFloat() < 0.65f * stageScale && embers.size < targetEmbers) {
            spawnEmber(450f, 710f, false)
        }
        for (i in embers.size - 1 downTo 0) {
            val e = embers[i]
            e.px = e.x
            e.py = e.y
            e.life += dt * (if (embers.size > targetEmbers + 6) 2.5f else 1f)
            e.x += (e.vx + wind * 320f + sin(time * 3.4f + i * 1.7f) * 22f) * dt
            e.y += e.vy * dt
            if (e.life >= e.maxLife) embers.removeAt(i)
        }
        for (i in motes.size - 1 downTo 0) {
            val m = motes[i]
            m.life += dt
            m.x += (m.vx + wind * 140f + sin(time * 1.6f + m.phase) * 10f) * dt
            m.y += m.vy * dt
            if (m.life >= m.maxLife) {
                motes.removeAt(i)
                spawnMote()
            }
        }
    }
}

private fun parseCrucSimulation(pack: RigSpritePack): CrucSimulation? =
    runCatching {
        val j = JSONObject(pack.jsonFiles.getValue("rig_spec.json"))
        val s1 = j.getJSONObject("s1")
        val s1b = s1.getJSONObject("base")
        val s1c = s1.getJSONObject("crystal")
        val s1sp = s1.getJSONObject("sprout")
        val s2 = j.getJSONObject("s2")
        val s2b = s2.getJSONObject("base")
        val s2t = s2.getJSONObject("trunk")
        val s2c = s2.getJSONObject("crystal")
        val s2Leaves =
            listOf(
                Triple("leaf_t", "s2_leaf_t", floatArrayOf(1.3f, 18f, -58f)),
                Triple("leaf_l", "s2_leaf_l", floatArrayOf(0.0f, -28f, -42f)),
                Triple("leaf_r", "s2_leaf_r", floatArrayOf(2.6f, 16f, -34f)),
            ).map { (k, sk, p) ->
                val o = s2.getJSONObject(k)
                CrucLeafSpec(
                    sk,
                    o.optFloat("nx"),
                    o.optFloat("ny"),
                    o.optFloat("w"),
                    o.optFloat("ax", 0.5f),
                    o.optFloat("ay", 0.5f),
                    p[0],
                    p[1],
                    p[2],
                )
            }
        val s3 = j.getJSONObject("s3")
        val s3b = s3.getJSONObject("base")
        val s3t = s3.getJSONObject("trunk")
        val s3cp = s3.getJSONObject("canopy")
        val s3rg = s3.getJSONObject("ring")
        val s3ob = s3.getJSONObject("orb")
        val s3Vines = ArrayList<CrucVineSpec>()
        s3.getJSONArray("vines").forEachObject { _, v ->
            s3Vines.add(
                CrucVineSpec(
                    v.getString("key"),
                    v.optFloat("nx"),
                    v.optFloat("ny"),
                    v.optFloat("w"),
                    v.optFloat("ax", 0.5f),
                    v.optFloat("ay", 0f),
                ),
            )
        }
        val s3Crystals = ArrayList<CrucCrystalSpec>()
        s3.getJSONArray("crystals").forEachObject { _, c ->
            s3Crystals.add(CrucCrystalSpec(c.getString("key"), c.optFloat("x"), c.optFloat("y"), c.optFloat("w"), c.optFloat("phase")))
        }
        CrucSimulation(
            CrucRigData(
                s1b.optFloat("cx", 450f),
                s1b.optFloat("bottomY", 785f),
                s1b.optFloat("w", 420f),
                s1c.optFloat("cx", 454f),
                s1c.optFloat("cy", 638f),
                s1c.optFloat("w", 66f),
                s1sp.optFloat("x", 454f),
                s1sp.optFloat("y", 630f),
                s1sp.optFloat("w", 80f),
                s1sp.optFloat("ax", 0.5f),
                s1sp.optFloat("ay", 0.92f),
                s2b.optFloat("cx", 450f),
                s2b.optFloat("bottomY", 815f),
                s2b.optFloat("w", 460f),
                s2t.optFloat("cx", 450f),
                s2t.optFloat("bottomY", 790f),
                s2t.optFloat("w", 420f),
                s2t.optFloat("rootFrac", 0.76f),
                s2t.optFloat("crownFrac", 0.56f),
                s2c.optFloat("nx", 0.5f),
                s2c.optFloat("ny", 0.45f),
                s2c.optFloat("w", 90f),
                s2Leaves,
                s3b.optFloat("cx", 450f),
                s3b.optFloat("bottomY", 845f),
                s3b.optFloat("w", 620f),
                s3t.optFloat("cx", 450f),
                s3t.optFloat("bottomY", 825f),
                s3t.optFloat("w", 540f),
                s3t.optFloat("rootFrac", 0.78f),
                s3t.optFloat("crownFrac", 0.54f),
                s3cp.optFloat("nx", 0.5f),
                s3cp.optFloat("ny", 0.35f),
                s3cp.optFloat("w", 680f),
                s3cp.optFloat("ax", 0.5f),
                s3cp.optFloat("ay", 0.5f),
                s3rg.optFloat("nx", 0.5f),
                s3rg.optFloat("ny", 0.42f),
                s3rg.optFloat("rx", 115f),
                s3rg.optFloat("ry", 48f),
                s3rg.optFloat("tilt", -0.35f),
                s3rg.optFloat("thick", 18f),
                s3ob.optFloat("w", 150f),
                s3Vines,
                s3Crystals,
            ),
        )
    }.getOrNull()

@Composable
internal fun CrucibleRigCanvas(
    stageProgress: Float,
    windScale: Float,
    interactive: Boolean,
    modifier: Modifier,
) {
    val pack = rememberRigSpritePack("crucible", listOf("rig_spec.json"))
    val sim = remember(pack) { pack?.let(::parseCrucSimulation) }
    if (pack == null || sim == null) {
        Box(modifier)
        return
    }

    var frameNanos by remember { mutableLongStateOf(0L) }
    var lastNanos by remember { mutableLongStateOf(0L) }
    val stage = stageProgress.coerceIn(1f, 12f)
    val windStrength = (windScale * 0.45f).coerceIn(0f, 1.25f)

    LaunchedEffect(sim) {
        while (true) {
            withFrameNanos { now ->
                val rawDt = if (lastNanos == 0L) 0.016f else ((now - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.045f)
                val dt = rawDt * CRUC_TIME_SCALE
                lastNanos = now
                sim.step(dt, windStrength, stage)
                frameNanos = now
            }
        }
    }

    val gestureMod =
        if (interactive) {
            Modifier
                .pointerInput(sim) {
                    detectTapGestures { off ->
                        val scale = min(size.width, size.height) / CRUC_W
                        val ox = (size.width - CRUC_W * scale) * 0.5f
                        val oy = (size.height - CRUC_W * scale) * 0.5f
                        val lx = (off.x - ox) / scale
                        val ly = (off.y - oy) / scale
                        sim.triggerPoke((if (lx < 450f) 1f else -1f) * 0.85f, lx, ly)
                    }
                }.pointerInput(sim) {
                    detectDragGestures { change, drag ->
                        if (abs(drag.x) > 4f) {
                            val scale = min(size.width, size.height) / CRUC_W
                            val ox = (size.width - CRUC_W * scale) * 0.5f
                            val oy = (size.height - CRUC_W * scale) * 0.5f
                            sim.triggerPoke(
                                sign(drag.x) * min(1.3f, abs(drag.x) * 0.04f),
                                (change.position.x - ox) / scale,
                                (change.position.y - oy) / scale,
                            )
                        }
                    }
                }
        } else {
            Modifier
        }

    Canvas(modifier = modifier.fillMaxSize().then(gestureMod)) {
        val tickRead = frameNanos
        if (tickRead < 0L) return@Canvas
        val scale = min(size.width, size.height) / CRUC_W
        val ox = (size.width - CRUC_W * scale) * 0.5f
        val oy = (size.height - CRUC_W * scale) * 0.5f

        drawIntoCanvas { composeCanvas ->
            val c = composeCanvas.nativeCanvas
            c.save()
            c.translate(ox, oy)
            c.scale(scale, scale)
            val lo = floor(stage).toInt().coerceIn(1, 12)
            val hi = min(12, lo + 1)
            val frac = stage - lo
            if (frac < 0.002f || lo == hi) {
                renderCrucStage(c, pack, sim, lo, 1f, windStrength)
            } else {
                val sm = smoothstep01(frac)
                renderCrucStage(c, pack, sim, lo, 1f - sm, windStrength)
                renderCrucStage(c, pack, sim, hi, sm, windStrength)
            }
            renderCrucParticles(c, sim, stage)
            c.restore()
        }
    }
}

private fun drawCrucSprite(
    c: android.graphics.Canvas,
    bmp: Bitmap?,
    sim: CrucSimulation,
    cx: Float,
    cy: Float,
    w: Float,
    ax: Float = 0.5f,
    ay: Float = 0.5f,
    angle: Float = 0f,
    sx: Float = 1f,
    sy: Float = 1f,
    alpha: Float = 1f,
) {
    if (bmp == null || alpha <= 0.005f) return
    val h = w * bmp.height / bmp.width
    c.save()
    c.translate(cx, cy)
    if (angle != 0f) c.rotate(angle * CRUC_RAD_TO_DEG)
    if (sx != 1f || sy != 1f) c.scale(sx, sy)
    sim.bmpPaint.setAlphaUnit(alpha)
    drawBitmapPart(c, bmp, 0, 0, bmp.width, bmp.height, -ax * w, -ay * h, w, h, sim.bmpPaint, sim.srcRect, sim.dstRect)
    c.restore()
}

private fun crucCrownXf(
    tx0: Float,
    ty0: Float,
    tw: Float,
    th: Float,
    rootFrac: Float,
    crownFrac: Float,
    theta: Float,
): CrucCrownXf {
    val rootY = ty0 + th * rootFrac
    val crownY = ty0 + th * crownFrac
    val pivotX = tx0 + tw * 0.5f
    val span = rootY - crownY
    return CrucCrownXf(pivotX, crownY, span * sin(theta) * 0.58f, span * (1f - cos(theta)) * 0.45f, theta)
}

private fun applyCrucCrown(
    c: android.graphics.Canvas,
    xf: CrucCrownXf,
) {
    c.translate(xf.pivotX + xf.dx, xf.crownY + xf.dy)
    c.rotate(xf.theta * CRUC_RAD_TO_DEG)
    c.translate(-xf.pivotX, -xf.crownY)
}

private fun drawCruc3ZoneTrunk(
    c: android.graphics.Canvas,
    bmp: Bitmap?,
    sim: CrucSimulation,
    tx0: Float,
    ty0: Float,
    tw: Float,
    th: Float,
    rootFrac: Float,
    crownFrac: Float,
    theta: Float,
    alpha: Float,
): CrucCrownXf {
    val xf = crucCrownXf(tx0, ty0, tw, th, rootFrac, crownFrac, theta)
    if (bmp == null || alpha <= 0.005f) return xf
    val iw = bmp.width
    val ih = bmp.height
    val rootSrcY = (ih * rootFrac).toInt().coerceIn(0, ih)
    val crownSrcY = (ih * crownFrac).toInt().coerceIn(0, ih)
    val rootDstY = th * rootFrac
    val crownDstY = th * crownFrac
    sim.bmpPaint.setAlphaUnit(alpha)

    drawBitmapPart(c, bmp, 0, rootSrcY, iw, ih - rootSrcY, tx0, ty0 + rootDstY, tw, th - rootDstY, sim.bmpPaint, sim.srcRect, sim.dstRect)
    val slices = 16
    val spanSrc = (rootSrcY - crownSrcY).toFloat()
    val spanDst = rootDstY - crownDstY
    for (i in slices - 1 downTo 0) {
        val u0 = i.toFloat() / slices
        val u1 = (i + 1).toFloat() / slices
        val sy0 = (crownSrcY + u0 * spanSrc).toInt().coerceIn(0, ih - 1)
        val sh = max(1, min(ih - sy0, ((u1 - u0) * spanSrc + 2.5f).toInt()))
        val dy0 = crownDstY + u0 * spanDst
        val dh = (u1 - u0) * spanDst + 2.0f
        val um = 1f - 0.5f * (u0 + u1)
        val ang = theta * smoothstep01(um)
        c.save()
        c.translate(xf.pivotX + xf.dx * (um * um), ty0 + dy0 + dh * 0.5f + xf.dy * (um * um))
        c.rotate(ang * CRUC_RAD_TO_DEG)
        drawBitmapPart(c, bmp, 0, sy0, iw, sh, -tw * 0.5f, -dh * 0.5f, tw, dh, sim.bmpPaint, sim.srcRect, sim.dstRect)
        c.restore()
    }
    c.save()
    applyCrucCrown(c, xf)
    drawBitmapPart(c, bmp, 0, 0, iw, min(ih, crownSrcY + 3), tx0, ty0, tw, crownDstY + 2f, sim.bmpPaint, sim.srcRect, sim.dstRect)
    c.restore()
    return xf
}

private fun drawCrucGlow(
    c: android.graphics.Canvas,
    sim: CrucSimulation,
    cx: Float,
    cy: Float,
    rx: Float,
    ry: Float,
    t: Float,
    alpha: Float,
    style: String,
) {
    if (alpha <= 0.005f) return
    val realT = t / CRUC_TIME_SCALE
    val pulse = 0.90f + 0.10f * sin(realT * (2f * PI.toFloat() / CRUC_BLINK_PERIOD_REAL_SEC) + cx * 0.01f)
    val a = min(1f, alpha * pulse)
    val colors =
        when (style) {
            "solar" ->
                intArrayOf(
                    AndroidColor.argb((0.58f * a * 255).toInt(), 255, 250, 215),
                    AndroidColor.argb((0.38f * a * 255).toInt(), 255, 205, 82),
                    AndroidColor.argb((0.18f * a * 255).toInt(), 255, 132, 24),
                    AndroidColor.argb(0, 255, 80, 0),
                )
            "crystal" ->
                intArrayOf(
                    AndroidColor.argb((0.52f * a * 255).toInt(), 255, 245, 195),
                    AndroidColor.argb((0.30f * a * 255).toInt(), 255, 192, 62),
                    AndroidColor.argb((0.12f * a * 255).toInt(), 255, 118, 18),
                    AndroidColor.argb(0, 255, 75, 0),
                )
            else ->
                intArrayOf(
                    AndroidColor.argb((0.48f * a * 255).toInt(), 255, 224, 118),
                    AndroidColor.argb((0.30f * a * 255).toInt(), 255, 136, 26),
                    AndroidColor.argb((0.13f * a * 255).toInt(), 225, 58, 8),
                    AndroidColor.argb(0, 180, 30, 0),
                )
        }
    c.save()
    c.translate(cx, cy)
    c.scale(1f, ry / max(1f, rx))
    sim.addPaint.shader = RadialGradient(0f, 0f, max(2f, rx), colors, floatArrayOf(0f, 0.32f, 0.66f, 1f), Shader.TileMode.CLAMP)
    c.drawCircle(0f, 0f, rx, sim.addPaint)
    sim.addPaint.shader = null
    c.restore()
}

private fun drawCrucSolarRays(
    c: android.graphics.Canvas,
    sim: CrucSimulation,
    cx: Float,
    cy: Float,
    maxR: Float,
    t: Float,
    alpha: Float,
) {
    if (alpha <= 0.01f) return
    c.save()
    c.translate(cx, cy)
    val rays = 10
    for (i in 0 until rays) {
        val baseAng = (i.toFloat() / rays) * (2f * PI.toFloat()) + t * 0.14f * (if (i % 2 == 0) 1f else -0.7f)
        val shimmer = 0.52f + 0.48f * sin(t * 1.7f + i * 1.9f)
        val rLen = maxR * (0.78f + 0.26f * sin(t * 1.1f + i * 2.3f))
        val spread = 0.075f + 0.03f * (i % 3)
        c.save()
        c.rotate(baseAng * CRUC_RAD_TO_DEG)
        sim.addPaint.shader =
            LinearGradient(
                0f,
                0f,
                rLen,
                0f,
                intArrayOf(
                    AndroidColor.argb((0.26f * shimmer * alpha * 255).toInt().coerceIn(0, 255), 255, 240, 175),
                    AndroidColor.argb((0.12f * shimmer * alpha * 255).toInt().coerceIn(0, 255), 255, 178, 52),
                    AndroidColor.argb(0, 255, 120, 10),
                ),
                floatArrayOf(0f, 0.45f, 1f),
                Shader.TileMode.CLAMP,
            )
        sim.fxPath.reset()
        sim.fxPath.moveTo(0f, 0f)
        sim.fxPath.lineTo(rLen, -rLen * spread)
        sim.fxPath.lineTo(rLen, rLen * spread)
        sim.fxPath.close()
        c.drawPath(sim.fxPath, sim.addPaint)
        sim.addPaint.shader = null
        c.restore()
    }
    c.restore()
}

private fun drawCrucOrbitalRing(
    c: android.graphics.Canvas,
    sim: CrucSimulation,
    cx: Float,
    cy: Float,
    rx: Float,
    ry: Float,
    tilt: Float,
    thick: Float,
    tSec: Float,
    isFront: Boolean,
    alpha: Float,
    dir: Float,
) {
    if (alpha <= 0.01f) return
    val segs = 28
    val startAng = if (isFront) 0f else PI.toFloat()
    val endAng = if (isFront) PI.toFloat() else (2f * PI.toFloat())
    c.save()
    c.translate(cx, cy)
    c.rotate(tilt * CRUC_RAD_TO_DEG)
    for (i in 0 until segs) {
        val a0 = lerpF(startAng, endAng, i.toFloat() / segs)
        val a1 = lerpF(startAng, endAng, (i + 1).toFloat() / segs)
        val mid = 0.5f * (a0 + a1)
        val wave = 0.62f + 0.38f * sin(mid * 3f - dir * tSec * 3.4f)
        val depthFade = if (isFront) 0.85f else 0.48f
        val segAlpha = (alpha * depthFade * wave * 255f).toInt().coerceIn(0, 255)
        sim.addStrokePaint.color =
            AndroidColor.argb(segAlpha, 255, (195 + 50 * wave).toInt().coerceAtMost(255), (85 + 95 * wave).toInt().coerceAtMost(255))
        sim.addStrokePaint.strokeWidth = thick * (0.42f + 0.35f * wave)
        c.drawLine(cos(a0) * rx, sin(a0) * ry, cos(a1) * rx, sin(a1) * ry, sim.addStrokePaint)
    }
    c.restore()
}

private fun drawCrucSparkle(
    c: android.graphics.Canvas,
    sim: CrucSimulation,
    x: Float,
    y: Float,
    size: Float,
    t: Float,
    phase: Float,
    alpha: Float,
    slotCount: Int = 1,
    slotIndex: Int = 0,
) {
    val realT = t / CRUC_TIME_SCALE
    val cycleSec = CRUC_BLINK_PERIOD_REAL_SEC * max(1, slotCount)
    val phaseOff = if (slotCount > 1) slotIndex * CRUC_BLINK_PERIOD_REAL_SEC else (phase % CRUC_BLINK_PERIOD_REAL_SEC)
    val localSec = (realT + phaseOff) % cycleSec
    if (localSec > CRUC_BLINK_WINDOW_REAL_SEC || alpha <= 0.01f) return
    val sWave = sin((localSec / CRUC_BLINK_WINDOW_REAL_SEC) * PI.toFloat())
    val wave = sWave * sWave
    if (wave < 0.04f) return
    val s = size * (0.55f + 0.65f * wave)
    val a = (wave * alpha * 0.92f * 255f).toInt().coerceIn(0, 255)
    c.save()
    c.translate(x, y)
    sim.addPaint.shader = null
    sim.addPaint.color = AndroidColor.argb(a, 255, 250, 215)
    sim.fxPath.reset()
    sim.fxPath.moveTo(0f, -s)
    sim.fxPath.quadTo(s * 0.14f, -s * 0.14f, s * 0.72f, 0f)
    sim.fxPath.quadTo(s * 0.14f, s * 0.14f, 0f, s)
    sim.fxPath.quadTo(-s * 0.14f, s * 0.14f, -s * 0.72f, 0f)
    sim.fxPath.quadTo(-s * 0.14f, -s * 0.14f, 0f, -s)
    c.drawPath(sim.fxPath, sim.addPaint)
    c.restore()
}

private fun drawCrucFlameLick(
    c: android.graphics.Canvas,
    sim: CrucSimulation,
    x: Float,
    y: Float,
    w: Float,
    h: Float,
    t: Float,
    phase: Float,
    alpha: Float,
    windBias: Float,
) {
    if (alpha <= 0.01f) return
    val flick = 0.82f + 0.18f * sin(t * 2.2f + phase)
    val sway = sin(t * 2.4f + phase) * 5.5f + windBias * 14f
    val fh = h * flick
    sim.addPaint.shader =
        LinearGradient(
            x,
            y,
            x + sway,
            y - fh,
            intArrayOf(
                AndroidColor.argb((0.52f * alpha * 255).toInt().coerceIn(0, 255), 255, 226, 115),
                AndroidColor.argb((0.35f * alpha * 255).toInt().coerceIn(0, 255), 255, 130, 24),
                AndroidColor.argb(0, 255, 70, 0),
            ),
            floatArrayOf(0f, 0.45f, 1f),
            Shader.TileMode.CLAMP,
        )
    sim.fxPath.reset()
    sim.fxPath.moveTo(x - w * 0.5f, y)
    sim.fxPath.quadTo(x - w * 0.35f + sway * 0.4f, y - fh * 0.55f, x + sway, y - fh)
    sim.fxPath.quadTo(x + w * 0.45f + sway * 0.35f, y - fh * 0.45f, x + w * 0.5f, y)
    sim.fxPath.close()
    c.drawPath(sim.fxPath, sim.addPaint)
    sim.addPaint.shader = null
}

private fun drawCrucSmokePlume(
    c: android.graphics.Canvas,
    pack: RigSpritePack,
    sim: CrucSimulation,
    sprKey: String,
    baseX: Float,
    baseY: Float,
    baseW: Float,
    riseDist: Float,
    period: Float,
    phaseOffset: Float,
    tSec: Float,
    alphaMax: Float,
    windBias: Float,
    flipX: Boolean,
) {
    val bmp = pack.bitmaps[sprKey] ?: return
    if (alphaMax <= 0.01f) return
    val p = ((tSec / period) + phaseOffset) % 1f
    val fadeIn = min(1f, p / 0.22f)
    val fadeOut = min(1f, (1f - p) / 0.34f)
    val env = smoothstep01(fadeIn) * fadeOut
    if (env <= 0.01f) return
    val curW = baseW * (0.84f + 0.38f * p)
    val curH = curW * bmp.height / bmp.width
    val curX = baseX + windBias * 40f * (p * p) + sin(tSec * 0.9f + phaseOffset * 6.28f) * 10f * p
    val curY = baseY - riseDist * p
    val flip = if (flipX) -1f else 1f
    val slices = 12
    c.save()
    c.translate(curX, curY)
    c.scale(flip, 1f)
    sim.bmpPaint.setAlphaUnit(min(1f, alphaMax * env))
    for (i in 0 until slices) {
        val sy0 = (i * bmp.height) / slices
        val sy1 = ((i + 1) * bmp.height) / slices
        val sh = sy1 - sy0
        if (sh <= 0) continue
        val u = 1f - (i + 0.5f) / slices
        val wave = sin(u * 4.5f - tSec * 1.3f + phaseOffset * 12f) * 8f * u
        val dy0 = (sy0.toFloat() / bmp.height) * curH
        val dh = (sh.toFloat() / bmp.height) * curH
        drawBitmapPart(
            c,
            bmp,
            0,
            sy0,
            bmp.width,
            sh,
            -curW * 0.5f + wave,
            -curH * 0.5f + dy0,
            curW,
            dh + 0.6f,
            sim.bmpPaint,
            sim.srcRect,
            sim.dstRect,
        )
    }
    c.restore()
}

private fun renderCrucStage(
    c: android.graphics.Canvas,
    pack: RigSpritePack,
    sim: CrucSimulation,
    st: Int,
    alpha: Float,
    windStrength: Float,
) {
    if (alpha <= 0.005f) return
    val t = sim.time
    val wb = sim.computeWind(t, windStrength) * 7.5f
    val r = sim.rig

    if (st == 1 || st == 2) {
        val isS2 = st == 2
        drawCrucGlow(c, sim, 452f, 665f, 136f, 70f, t, alpha * (if (isS2) 0.32f else 0.26f), "lava")
        drawCrucSmokePlume(c, pack, sim, "smoke1", 332f, 645f, 86f, 125f, 6.4f, 0.05f, t, alpha * (if (isS2) 0.42f else 0.38f), wb, false)
        drawCrucSmokePlume(
            c,
            pack,
            sim,
            "smoke2",
            454f,
            if (isS2) 495f else 525f,
            84f,
            135f,
            6.0f,
            0.38f,
            t,
            alpha * (if (isS2) 0.40f else 0.36f),
            wb,
            false,
        )
        drawCrucSmokePlume(c, pack, sim, "smoke3", 574f, 645f, 88f, 125f, 6.6f, 0.68f, t, alpha * (if (isS2) 0.42f else 0.38f), wb, false)
        val bBmp = pack.bitmaps["s1_base"] ?: return
        val bh = r.s1BaseW * bBmp.height / bBmp.width
        drawCrucSprite(c, bBmp, sim, r.s1BaseCx, r.s1BaseBot - bh * 0.5f, r.s1BaseW, alpha = alpha)
        val pulse = 1f + 0.015f * sin(t * 2.2f)
        drawCrucGlow(c, sim, r.s1CrCx, r.s1CrCy, 62f, 62f, t + 0.6f, alpha * (if (isS2) 0.46f else 0.40f), "crystal")
        drawCrucSprite(
            c,
            pack.bitmaps["s1_crystal"],
            sim,
            r.s1CrCx,
            r.s1CrCy - (if (isS2) 2f else 0f),
            r.s1CrW,
            sx = pulse,
            sy = pulse,
            alpha = alpha,
        )
        drawCrucSparkle(c, sim, r.s1CrCx + 4f, r.s1CrCy - 12f, 13f, t, 0.4f, alpha * 0.75f)
        if (st == 1) {
            drawCrucGlow(c, sim, r.s1SpX + sin(sim.s1Angle) * 35f, r.s1SpY - 52f, 52f, 48f, t + 1.4f, alpha * 0.26f, "crystal")
            drawCrucSprite(c, pack.bitmaps["s1_sprout"], sim, r.s1SpX, r.s1SpY, r.s1SpW, r.s1SpAx, r.s1SpAy, sim.s1Angle, alpha = alpha)
        } else {
            drawCrucGlow(c, sim, 454f + sin(sim.s1Angle) * 42f, 520f, 72f, 62f, t + 1.4f, alpha * 0.32f, "crystal")
            drawCrucSprite(c, pack.bitmaps["s02_seedling"], sim, 454f, 622f, 122f, 0.48f, 0.92f, sim.s1Angle * 0.85f, alpha = alpha)
        }
        drawCrucSprite(c, pack.bitmaps["s1_base_lip"], sim, r.s1BaseCx, r.s1BaseBot - bh * 0.5f, r.s1BaseW, alpha = alpha)
        drawCrucGlow(c, sim, r.s1BaseCx, r.s1BaseBot - bh * 0.30f, 134f, 48f, t, alpha * (if (isS2) 0.40f else 0.34f), "lava")
        return
    }

    CRUC_INT_STAGES[st]?.let { sp ->
        val spr = pack.bitmaps[sp.key] ?: return
        val h = sp.w * spr.height / spr.width
        val x0 = sp.cx - sp.w * 0.5f
        val y0 = sp.bottomY - h
        val prog = (st - 3) / 5f
        drawCrucGlow(c, sim, sp.cx, sp.bottomY - h * 0.22f, sp.lavaW, 74f + 22f * prog, t, alpha * (0.36f + 0.16f * prog), "lava")
        drawCrucSmokePlume(
            c,
            pack,
            sim,
            "smoke1",
            sp.cx - sp.w * 0.40f,
            sp.bottomY - h * 0.26f,
            sp.smokeW,
            135f + 32f * prog,
            6.4f,
            0.04f,
            t,
            alpha * sp.smokeA,
            wb,
            false,
        )
        drawCrucSmokePlume(
            c,
            pack,
            sim,
            "smoke3",
            sp.cx + sp.w * 0.40f,
            sp.bottomY - h * 0.27f,
            sp.smokeW,
            135f + 32f * prog,
            6.6f,
            0.36f,
            t,
            alpha * sp.smokeA,
            wb,
            false,
        )
        if (st >=
            6
        ) {
            drawCrucSmokePlume(
                c,
                pack,
                sim,
                "smoke2",
                sp.cx + sp.w * 0.12f,
                y0 + h * 0.14f,
                82f + 10f * prog,
                132f,
                5.9f,
                0.62f,
                t,
                alpha * (0.30f + 0.08f * prog),
                wb,
                true,
            )
        }
        val xf = drawCruc3ZoneTrunk(c, spr, sim, x0, y0, sp.w, h, sp.rootFrac, sp.crownFrac, sim.trunkAngle * sp.bendMul, alpha)
        c.save()
        if (st >= 4) applyCrucCrown(c, xf)
        val crx = x0 + sp.w * sp.cnx
        val cry = y0 + h * sp.cny
        drawCrucGlow(c, sim, crx, cry, sp.crRad, sp.crRad, t + 0.45f, alpha * (0.44f + 0.20f * prog), "crystal")
        val intSlots = if (sp.dualSpark) 2 else 1
        drawCrucSparkle(c, sim, crx + 5f, cry - 12f, 14f + 5f * prog, t, 0.7f, alpha * (0.78f + 0.18f * prog), intSlots, 0)
        if (sp.dualSpark) drawCrucSparkle(c, sim, crx - 13f, cry + 5f, 12f + 3f * prog, t, 2.5f, alpha * 0.84f, intSlots, 1)
        if (st >=
            7
        ) {
            drawCrucGlow(c, sim, sp.cx, y0 + h * 0.24f, sp.w * 0.36f, h * 0.16f, t + 1.2f, alpha * (0.28f + 0.10f * prog), "crystal")
        }
        c.restore()
        drawCrucGlow(c, sim, sp.cx, sp.bottomY - h * 0.12f, sp.lavaW * 0.88f, 52f + 12f * prog, t, alpha * (0.40f + 0.14f * prog), "lava")
        return
    }

    if (st == 5) {
        drawCrucGlow(c, sim, 450f, 680f, 172f, 84f, t, alpha * 0.42f, "lava")
        drawCrucSmokePlume(c, pack, sim, "smoke1", 304f, 650f, 100f, 150f, 6.2f, 0.0f, t, alpha * 0.48f, wb, false)
        drawCrucSmokePlume(c, pack, sim, "smoke3", 596f, 650f, 100f, 150f, 6.4f, 0.42f, t, alpha * 0.48f, wb, false)
        val bBmp = pack.bitmaps["s2_base"] ?: return
        val bh = 405f * bBmp.height / bBmp.width
        drawCrucSprite(c, bBmp, sim, 450f, 804f - bh * 0.5f, 405f, alpha = alpha)
        val tBmp = pack.bitmaps["s4_young_tree"] ?: return
        val th = 330f * tBmp.height / tBmp.width
        val tx0 = 450f - 165f
        val ty0 = 768f - th
        val xf = drawCruc3ZoneTrunk(c, tBmp, sim, tx0, ty0, 330f, th, 0.78f, 0.60f, sim.trunkAngle * 1.12f, alpha)
        c.save()
        applyCrucCrown(c, xf)
        val lev = -(0.5f - 0.5f * cos(t * 1.5f)) * 3.5f
        val cx = tx0 + 330f * 0.505f
        val cy = ty0 + th * 0.44f + lev
        drawCrucGlow(c, sim, cx, cy, 78f, 78f, t + 0.5f, alpha * 0.54f, "crystal")
        drawCrucSprite(c, pack.bitmaps["s1_crystal"], sim, cx, cy, 66f, alpha = alpha)
        drawCrucSparkle(c, sim, cx + 4f, cy - 10f, 15f, t, 0.6f, alpha * 0.85f)
        pack.bitmaps["s4_young_tree_lip"]?.let { lip ->
            sim.bmpPaint.setAlphaUnit(alpha)
            drawBitmapPart(c, lip, 0, 0, lip.width, lip.height, tx0, ty0, 330f, th, sim.bmpPaint, sim.srcRect, sim.dstRect)
        }
        c.restore()
        drawCrucGlow(c, sim, 450f, 804f - bh * 0.30f, 168f, 56f, t, alpha * 0.46f, "lava")
        return
    }

    if (st == 9) {
        drawCrucGlow(c, sim, 450f, 695f, 220f, 102f, t, alpha * 0.58f, "lava")
        drawCrucSmokePlume(c, pack, sim, "smoke1", 242f, 665f, 122f, 176f, 6.4f, 0.0f, t, alpha * 0.60f, wb, false)
        drawCrucSmokePlume(c, pack, sim, "smoke3", 658f, 660f, 122f, 176f, 6.6f, 0.25f, t, alpha * 0.60f, wb, false)
        val bBmp = pack.bitmaps["s2_base"] ?: return
        val bh = r.s2BaseW * bBmp.height / bBmp.width
        drawCrucSprite(c, bBmp, sim, r.s2BaseCx, r.s2BaseBot - bh * 0.5f, r.s2BaseW, alpha = alpha)
        val tBmp = pack.bitmaps["s2_trunk"] ?: return
        val th = r.s2TrW * tBmp.height / tBmp.width
        val tx0 = r.s2TrCx - r.s2TrW * 0.5f
        val ty0 = r.s2TrBot - th
        val xf = drawCruc3ZoneTrunk(c, tBmp, sim, tx0, ty0, r.s2TrW, th, r.s2TrRoot, r.s2TrCrown, sim.trunkAngle, alpha)
        c.save()
        applyCrucCrown(c, xf)
        val lev = -(0.5f - 0.5f * cos(t * 1.45f)) * 4.5f
        val crx = tx0 + r.s2TrW * r.s2CrNx
        val cry = ty0 + th * r.s2CrNy + lev
        val crScale = 1f + 0.016f * sin(t * 2.1f)
        drawCrucGlow(c, sim, crx, cry, 108f, 108f, t + 0.4f, alpha * 0.72f, "crystal")
        drawCrucSprite(c, pack.bitmaps["s2_crystal"], sim, crx, cry, r.s2CrW, sx = crScale, sy = crScale, alpha = alpha)
        drawCrucSparkle(c, sim, crx + 6f, cry - 16f, 21f, t, 0.8f, alpha)
        pack.bitmaps["s2_trunk_lip"]?.let { lip ->
            sim.bmpPaint.setAlphaUnit(alpha)
            drawBitmapPart(c, lip, 0, 0, lip.width, lip.height, tx0, ty0, r.s2TrW, th, sim.bmpPaint, sim.srcRect, sim.dstRect)
        }
        for (lf in r.s2Leaves) {
            val lx = tx0 + r.s2TrW * lf.nx
            val ly = ty0 + th * lf.ny
            val flutter = sim.trunkAngle * 0.25f + sin(t * 2.1f + lf.ph) * (0.016f + windStrength * 0.028f)
            val breath = 1f + 0.012f * sin(t * 1.6f + lf.ph)
            drawCrucSprite(c, pack.bitmaps[lf.key], sim, lx, ly, lf.w, lf.ax, lf.ay, flutter, breath, breath, alpha)
            drawCrucGlow(c, sim, lx, ly - 24f, lf.w * 0.42f, lf.w * 0.28f, t + lf.ph, alpha * 0.44f, "crystal")
            drawCrucFlameLick(c, sim, lx + lf.fxOff, ly + lf.fyOff, 14f, 34f, t, lf.ph, alpha * 0.56f, wb)
        }
        c.restore()
        drawCrucGlow(c, sim, r.s2BaseCx, r.s2BaseBot - bh * 0.28f, 190f, 64f, t, alpha * 0.64f, "lava")
        return
    }

    // Stages 10, 11, 12
    val lvl = (st - 10) / 2f
    drawCrucGlow(c, sim, 450f, 710f, 310f, 140f, t, alpha * (0.68f + 0.18f * lvl), "lava")
    if (st >= 11) drawCrucGlow(c, sim, 455f, 360f, 280f, 245f, t + 0.5f, alpha * (0.54f + 0.18f * lvl), "solar")
    drawCrucSmokePlume(c, pack, sim, "smoke1", 195f, 700f, 162f, 245f, 6.4f, 0.0f, t, alpha * (0.68f + 0.12f * lvl), wb, false)
    drawCrucSmokePlume(c, pack, sim, "smoke3", 705f, 695f, 164f, 245f, 6.6f, 0.16f, t, alpha * (0.68f + 0.12f * lvl), wb, false)
    if (st >= 12) {
        drawCrucSmokePlume(c, pack, sim, "smoke2", 345f, 665f, 128f, 210f, 6.8f, 0.30f, t, alpha * 0.52f, wb, false)
        drawCrucSmokePlume(c, pack, sim, "smoke2", 565f, 665f, 128f, 210f, 7.1f, 0.82f, t, alpha * 0.52f, wb, true)
    }

    val bBmp = pack.bitmaps["s3_base"] ?: return
    val bh = r.s3BaseW * bBmp.height / bBmp.width
    drawCrucSprite(c, bBmp, sim, r.s3BaseCx, r.s3BaseBot - bh * 0.5f, r.s3BaseW, alpha = alpha)

    val tBmp = pack.bitmaps["s3_trunk"] ?: return
    val th = r.s3TrW * tBmp.height / tBmp.width
    val tx0 = r.s3TrCx - r.s3TrW * 0.5f
    val ty0 = r.s3TrBot - th
    val xf = crucCrownXf(tx0, ty0, r.s3TrW, th, r.s3TrRoot, r.s3TrCrown, sim.trunkAngle)

    val cpBmp = pack.bitmaps["s3_canopy_core"]
    val cpH = if (cpBmp != null) r.s3CpW * cpBmp.height / cpBmp.width else r.s3CpW
    val cpX0 = (tx0 + r.s3TrW * r.s3CpNx) - r.s3CpW * r.s3CpAx
    val cpY0 = (ty0 + th * r.s3CpNy) - cpH * r.s3CpAy
    val cpBreath = 1f + 0.010f * sin(t * 1.2f)

    if (st >= 11) {
        c.save()
        applyCrucCrown(c, xf)
        drawCrucSprite(
            c,
            cpBmp,
            sim,
            tx0 + r.s3TrW * r.s3CpNx,
            ty0 + th * r.s3CpNy,
            r.s3CpW,
            r.s3CpAx,
            r.s3CpAy,
            sim.trunkAngle * 0.08f,
            cpBreath,
            cpBreath,
            alpha,
        )
        c.restore()
    }

    drawCruc3ZoneTrunk(c, tBmp, sim, tx0, ty0, r.s3TrW, th, r.s3TrRoot, r.s3TrCrown, sim.trunkAngle, alpha)

    c.save()
    applyCrucCrown(c, xf)
    if (st == 10) {
        val clusters =
            listOf(
                Triple("s2_leaf_l", 0.21f to 0.26f, 235f to 0f),
                Triple("s2_leaf_t", 0.51f to 0.12f, 355f to 1.3f),
                Triple(
                    "s2_leaf_r",
                    0.80f to 0.27f,
                    225f to 2.5f,
                ),
            )
        for ((sk, pos, wp) in clusters) {
            val fl = sim.trunkAngle * 0.22f + sin(t * 1.9f + wp.second) * (0.015f + windStrength * 0.025f)
            drawCrucSprite(
                c,
                pack.bitmaps[sk],
                sim,
                tx0 + r.s3TrW * pos.first,
                ty0 + th * pos.second,
                wp.first,
                0.5f,
                0.6f,
                fl,
                alpha = alpha,
            )
        }
    }
    if (st >= 12) {
        r.s3Vines.forEachIndexed { idx, v ->
            val pv = sim.vines[idx % sim.vines.size]
            drawCrucSprite(
                c,
                pack.bitmaps[v.key],
                sim,
                tx0 + r.s3TrW * v.nx,
                ty0 + th * v.ny,
                v.w,
                v.ax,
                v.ay,
                pv.a - sim.trunkAngle * 0.55f,
                alpha = alpha,
            )
        }
    }
    if (st >= 11) {
        CRUC_S3_BUSHES.forEachIndexed { idx, b ->
            val pb = sim.bushes[idx]
            val bScale = 1f + 0.016f * sin(t * 1.8f + b.ph)
            drawCrucSprite(
                c,
                pack.bitmaps[b.key],
                sim,
                cpX0 + r.s3CpW * b.nx,
                cpY0 + cpH * b.ny,
                r.s3CpW * b.wf,
                b.ax,
                b.ay,
                pb.a,
                bScale,
                bScale,
                alpha,
            )
        }
    }

    val lev = -(0.5f - 0.5f * cos(t * 1.25f)) * 5.5f
    val ox = tx0 + r.s3TrW * r.s3RingNx
    val oy = ty0 + th * r.s3RingNy + lev
    if (st == 10) {
        drawCrucGlow(c, sim, ox, oy + 26f, 130f, 130f, t + 0.4f, alpha * 0.92f, "crystal")
        drawCrucSprite(c, pack.bitmaps["s2_crystal"], sim, ox, oy + 26f, 118f, alpha = alpha)
        drawCrucSparkle(c, sim, ox + 6f, oy + 4f, 24f, t, 0.8f, alpha)
    } else {
        if (st >= 12) drawCrucSolarRays(c, sim, ox, oy, 235f, t, alpha * 0.94f)
        drawCrucGlow(c, sim, ox, oy, 185f, 185f, t, alpha * (0.86f + 0.14f * lvl), "solar")
        drawCrucOrbitalRing(c, sim, ox, oy, r.s3RingRx * 1.06f, r.s3RingRy * 1.05f, r.s3RingTilt, r.s3RingThick, t, false, alpha, 1f)
        if (st >=
            12
        ) {
            drawCrucOrbitalRing(
                c,
                sim,
                ox,
                oy,
                r.s3RingRx * 0.92f,
                r.s3RingRy * 0.96f,
                0.52f,
                r.s3RingThick * 0.78f,
                t * 1.15f + 1.4f,
                false,
                alpha * 0.84f,
                -1f,
            )
        }
        val orbPulse = 1f + 0.024f * sin(t * 2.2f)
        drawCrucSprite(
            c,
            pack.bitmaps["s3_orb"],
            sim,
            ox,
            oy,
            r.s3OrbW,
            angle = sin(t * 0.7f) * 0.04f,
            sx = orbPulse,
            sy = orbPulse,
            alpha = alpha,
        )
        drawCrucGlow(c, sim, ox, oy, 118f, 118f, t + 1.1f, alpha * (0.76f + 0.14f * lvl), "solar")
        drawCrucOrbitalRing(c, sim, ox, oy, r.s3RingRx * 1.06f, r.s3RingRy * 1.05f, r.s3RingTilt, r.s3RingThick, t, true, alpha, 1f)
        if (st >=
            12
        ) {
            drawCrucOrbitalRing(
                c,
                sim,
                ox,
                oy,
                r.s3RingRx * 0.92f,
                r.s3RingRy * 0.96f,
                0.52f,
                r.s3RingThick * 0.78f,
                t * 1.15f + 1.4f,
                true,
                alpha * 0.84f,
                -1f,
            )
        }
        drawCrucGlow(c, sim, ox, ty0 + th * 0.14f, 240f, 120f, t + 2.0f, alpha * 0.45f, "crystal")
    }
    pack.bitmaps["s3_trunk_lip"]?.let { lip ->
        sim.bmpPaint.setAlphaUnit(alpha)
        drawBitmapPart(c, lip, 0, 0, lip.width, lip.height, tx0, ty0, r.s3TrW, th, sim.bmpPaint, sim.srcRect, sim.dstRect)
    }
    c.restore()

    val activeCrystals = if (st == 10 && r.s3Crystals.size >= 3) listOf(r.s3Crystals[1], r.s3Crystals[2]) else r.s3Crystals
    activeCrystals.forEachIndexed { cIdx, fc ->
        val fxX = fc.x + xf.dx * 0.35f
        val fxY = fc.y + sin(t * 1.35f + fc.phase) * 7.5f
        drawCrucGlow(c, sim, fxX, fxY, 52f, 52f, t + fc.phase, alpha * 0.90f, "crystal")
        drawCrucSprite(c, pack.bitmaps[fc.key], sim, fxX, fxY, fc.w, angle = sin(t * 0.95f + fc.phase) * 0.07f, alpha = alpha)
        drawCrucSparkle(c, sim, fxX + 2f, fxY - 6f, 15f, t, fc.phase, alpha, slotCount = activeCrystals.size, slotIndex = cIdx)
    }

    drawCrucGlow(c, sim, r.s3BaseCx - 8f, r.s3BaseBot - bh * 0.24f, 265f, 86f, t, alpha * (0.80f + 0.20f * lvl), "lava")
    drawCrucGlow(c, sim, r.s3BaseCx - 145f, r.s3BaseBot - bh * 0.30f, 105f, 48f, t + 1.3f, alpha * 0.68f, "lava")
    drawCrucGlow(c, sim, r.s3BaseCx + 150f, r.s3BaseBot - bh * 0.30f, 105f, 48f, t + 2.7f, alpha * 0.68f, "lava")
}

private fun renderCrucParticles(
    c: android.graphics.Canvas,
    sim: CrucSimulation,
    stage: Float,
) {
    for (e in sim.embers) {
        val p = (e.life / e.maxLife).coerceIn(0f, 1f)
        val a = sin(p * PI.toFloat()) * 0.92f
        if (a <= 0.02f) continue
        val dx = e.x - e.px
        val dy = e.y - e.py
        sim.addStrokePaint.color = AndroidColor.argb((a * 0.50f * 255).toInt().coerceIn(0, 255), 255, 145, 35)
        sim.addStrokePaint.strokeWidth = max(1f, e.r * 0.82f)
        c.drawLine(e.x, e.y, e.x - dx * 3.6f, e.y - dy * 3.6f, sim.addStrokePaint)
        sim.addPaint.shader = null
        sim.addPaint.color = AndroidColor.argb((a * 255).toInt().coerceIn(0, 255), 255, 224, 130)
        c.drawCircle(e.x, e.y, e.r * 1.4f, sim.addPaint)
    }
    val moteWeight = ((stage - 7.5f) / 3f).coerceIn(0f, 1f)
    if (moteWeight > 0.02f) {
        for (m in sim.motes) {
            val p = (m.life / m.maxLife).coerceIn(0f, 1f)
            val tw = 0.65f + 0.35f * sin(sim.time * 1.4f + m.phase)
            val a = sin(p * PI.toFloat()) * tw * 0.80f * moteWeight
            if (a <= 0.02f) continue
            sim.addPaint.shader = null
            sim.addPaint.color = AndroidColor.argb((a * 255).toInt().coerceIn(0, 255), 255, 232, 145)
            c.drawCircle(m.x, m.y, m.r * 1.4f, sim.addPaint)
        }
    }
}
