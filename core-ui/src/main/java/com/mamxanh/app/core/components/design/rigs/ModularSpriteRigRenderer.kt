package com.mamxanh.app.core.components.design.rigs

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Shader
import androidx.compose.foundation.Canvas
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
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random
import android.graphics.Color as AndroidColor

private data class GlowProfile(
    val durationSec: Float = 3.0f,
    val gapSec: Float = 2.0f,
    val strength: Float = 0.52f,
)

private data class GenericStage(
    val id: Int,
    val baseKey: String,
    val swayAmp: Float,
    val flutterAmp: Float,
    val fxScale: Float,
    val plantH: Float,
    val emergeBase: Float,
    val nodes: List<JSONObject>,
)

private data class GenericRigScene(
    val canvasSize: Float,
    val timeScale: Float,
    val maxStepDt: Float,
    val stageCrossfade: String,
    val wind: WindProfile,
    val glow: GlowProfile,
    val springDefs: List<SpringDef>,
    val springActiveStage: Map<String, Int>,
    val particleConfigs: List<JSONObject>,
    val stages: List<GenericStage>,
)

private data class InkDripTip(
    var x: Float = 450f,
    var y: Float = 300f,
    var progress: Float,
    var rate: Float,
    val maxR: Float,
    val floorY: Float,
    val gravity: Float,
    var weight: Float = 0f,
)

private data class FallingDropItem(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val r: Float,
    val alpha: Float,
    val floorY: Float,
    val gravity: Float,
)

private data class OvalRippleItem(
    val x: Float,
    val y: Float,
    var rx: Float,
    var ry: Float,
    val maxRx: Float,
    val growRx: Float,
    val growRy: Float,
    val fadeRate: Float,
    var alpha: Float,
    val rgb: Int,
    val strokeW: Float,
)

private data class SpriteDripState(
    var isFall: Boolean,
    var timer: Float,
    var swellDur: Float,
    var x: Float = 450f,
    var y: Float = 480f,
    var vy: Float = 60f,
    var alpha: Float = 0.92f,
)

private data class DeferredChild(
    val node: JSONObject,
    val wx: Float,
    val wy: Float,
    val wAng: Float,
    val alpha: Float,
    val emergeScale: Float,
)

private data class EmberTrailItem(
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

private data class SimpleMoteItem(
    var x: Float,
    var y: Float,
    val vx: Float,
    val vy: Float,
    val r: Float,
    var life: Float,
    val maxLife: Float,
    val phase: Float,
    val speed: Float,
    val flag: Boolean,
    val tier: Float,
)

private data class MossSpeckItem(
    val nx: Float,
    val ny: Float,
    val r: Float,
    val ph: Float,
    val sp: Float,
    val warm: Boolean,
)

private data class CrownMoteItem(
    val u: Float,
    val v: Float,
    val r: Float,
    val ph: Float,
    val sp: Float,
    val tint: Boolean,
)

private class GenericRigRuntime(
    val scene: GenericRigScene,
) {
    val scratch = RigDrawScratch()
    val springs = LinkedHashMap<String, SpringState>()
    val inkDripTips = LinkedHashMap<String, InkDripTip>()
    val spriteDrips = LinkedHashMap<String, SpriteDripState>()
    val fallingDrops = ArrayList<FallingDropItem>()
    val ripples = ArrayList<OvalRippleItem>()
    val deferredFront = ArrayList<DeferredChild>()

    val emberTrails = ArrayList<EmberTrailItem>()
    val particlePools = HashMap<Int, MutableList<SimpleMoteItem>>()
    val mossSpeckCache = HashMap<Int, List<MossSpeckItem>>()
    val conduitBuffers = HashMap<String, Pair<Bitmap, Canvas>>()
    val orbitPath = Path()
    val conduitPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    val xferSrcIn = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
    val xferSrcAtop = PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP)
    val crownMotes =
        List(28) { i ->
            CrownMoteItem(
                u = 0.08f + ((i * 0.6180339f) % 0.84f),
                v = 0.05f + ((i * 0.381966f) % 0.62f),
                r = 1.8f + (i % 4) * 1.0f,
                ph = i * 1.13f,
                sp = 0.85f + (i % 5) * 0.32f,
                tint = i % 3 == 0,
            )
        }

    var simTime = 0f
    var lastDt = 0.008f
    var lastWindScale = 1f
    var lastWindSample = 0f

    init {
        for (def in scene.springDefs) {
            springs[def.id] = SpringState(def)
        }
        scene.particleConfigs.forEachIndexed { idx, cfg ->
            val kind = cfg.optString("kind")
            val count = cfg.optInt("count", 24)
            val seed = cfg.optInt("seed", 1001 + idx * 100)
            when (kind) {
                "ember_trails" -> {
                    val initCount = cfg.optInt("initCount", 12)
                    val sx = cfg.optFloat("spawnX", 450f)
                    val sy = cfg.optFloat("spawnY", 680f)
                    repeat(initCount) {
                        spawnEmberTrail(sx, sy - 30f)
                        emberTrails.last().life = Random.nextFloat() * 1.5f
                    }
                }
                "drifting_motes" -> {
                    val list = ArrayList<SimpleMoteItem>(count)
                    repeat(count) { list.add(newDriftingMote()) }
                    particlePools[idx] = list
                }
                "gold_motes" -> {
                    val xMin = cfg.optFloat("xMin", 210f)
                    val xSpan = cfg.optFloat("xSpan", 480f)
                    val yMin = cfg.optFloat("yMin", 150f)
                    val ySpan = cfg.optFloat("ySpan", 550f)
                    particlePools[idx] =
                        MutableList(count) { i ->
                            val rng = Random(seed + i)
                            SimpleMoteItem(
                                x = xMin + rng.nextFloat() * xSpan,
                                y = yMin + rng.nextFloat() * ySpan,
                                vx = 0f,
                                vy = 0f,
                                r = 1.1f + rng.nextFloat() * 2.0f,
                                life = 0f,
                                maxLife = 1f,
                                phase = rng.nextFloat() * (2f * PI.toFloat()),
                                speed = 0.22f + rng.nextFloat() * 0.40f,
                                flag = false,
                                tier = i.toFloat() / max(1, count),
                            )
                        }
                }
                "rising_glow_embers" -> {
                    particlePools[idx] =
                        MutableList(count) { i ->
                            val rng = Random(seed + i)
                            SimpleMoteItem(
                                x = (rng.nextFloat() - 0.5f) * 420f,
                                y = rng.nextFloat(),
                                vx = 0f,
                                vy = 26f + rng.nextFloat() * 44f,
                                r = 1.8f + rng.nextFloat() * 3.4f,
                                life = 0f,
                                maxLife = 1f,
                                phase = rng.nextFloat() * (2f * PI.toFloat()),
                                speed = 1f,
                                flag = false,
                                tier = i.toFloat() / max(1, count),
                            )
                        }
                }
                "floating_star_motes" -> {
                    particlePools[idx] =
                        MutableList(count) { i ->
                            val rng = Random(seed + i)
                            SimpleMoteItem(
                                x = (rng.nextFloat() - 0.5f) * 0.85f,
                                y = rng.nextFloat(),
                                vx = 0f,
                                vy = 0.028f + rng.nextFloat() * 0.042f,
                                r = 1.8f + rng.nextFloat() * 3.4f,
                                life = 0f,
                                maxLife = 1f,
                                phase = rng.nextFloat() * (2f * PI.toFloat()),
                                speed = 1f,
                                flag = rng.nextFloat() > 0.25f,
                                tier = i.toFloat() / max(1, count),
                            )
                        }
                }
                "floating_nectar_motes" -> {
                    particlePools[idx] =
                        MutableList(count) { i ->
                            val rng = Random(seed + i)
                            SimpleMoteItem(
                                x = (rng.nextFloat() - 0.5f) * 520f,
                                y = rng.nextFloat() * 440f,
                                vx = 0f,
                                vy = 0f,
                                r = 1.8f + rng.nextFloat() * 3.0f,
                                life = rng.nextFloat(),
                                maxLife = 1f,
                                phase = rng.nextFloat() * (2f * PI.toFloat()),
                                speed = 1f,
                                flag = false,
                                tier = i.toFloat() / max(1, count),
                            )
                        }
                }
                "drifting_spores" -> {
                    particlePools[idx] =
                        MutableList(count) { i ->
                            val rng = Random(seed + i)
                            SimpleMoteItem(
                                x = 220f + rng.nextFloat() * 360f,
                                y = 260f + rng.nextFloat() * 260f,
                                vx = (rng.nextFloat() - 0.5f) * 14f,
                                vy = -(14f + rng.nextFloat() * 24f),
                                r = 1.5f + rng.nextFloat() * 2.4f,
                                life = rng.nextFloat(),
                                maxLife = 1f,
                                phase = rng.nextFloat() * (2f * PI.toFloat()),
                                speed = 1f,
                                flag = i % 3 != 0,
                                tier = i.toFloat() / max(1, count),
                            )
                        }
                }
            }
        }
    }

    private fun spawnEmberTrail(
        x: Float,
        y: Float,
    ) {
        emberTrails.add(
            EmberTrailItem(
                x = x + (Random.nextFloat() - 0.5f) * 240f,
                y = y + (Random.nextFloat() - 0.5f) * 80f,
                px = x,
                py = y,
                vx = (Random.nextFloat() - 0.5f) * 24f,
                vy = -(36f + Random.nextFloat() * 62f),
                r = 1.7f + Random.nextFloat() * 2.3f,
                life = 0f,
                maxLife = 1.5f + Random.nextFloat() * 2.2f,
            ),
        )
    }

    private fun newDriftingMote(): SimpleMoteItem =
        SimpleMoteItem(
            x = 195f + Random.nextFloat() * 510f,
            y = 120f + Random.nextFloat() * 440f,
            vx = (Random.nextFloat() - 0.5f) * 16f,
            vy = -(6f + Random.nextFloat() * 14f),
            r = 1.5f + Random.nextFloat() * 2.4f,
            life = Random.nextFloat() * 2.5f,
            maxLife = 3.0f + Random.nextFloat() * 3.0f,
            phase = Random.nextFloat() * (2f * PI.toFloat()),
            speed = 1f,
            flag = false,
            tier = 0f,
        )

    fun step(
        dt: Float,
        windScale: Float,
        stageProgress: Float,
    ) {
        lastDt = dt
        lastWindScale = windScale
        simTime += dt

        val maxIdx = scene.stages.lastIndex
        val clamped = stageProgress.coerceIn(1f, scene.stages.size.toFloat())
        val i0 = (floor(clamped).toInt() - 1).coerceIn(0, maxIdx)
        val i1 = min(maxIdx, i0 + 1)
        val frac = if (i0 == i1) 0f else clamped - (i0 + 1)
        val stCur = scene.stages[clamped.roundToInt().coerceIn(1, scene.stages.size) - 1]
        val stageSway = lerpF(scene.stages[i0].swayAmp, scene.stages[i1].swayAmp, frac)
        val stageFlutter = stCur.flutterAmp
        val windEff = (windScale * scene.wind.scaleMul).coerceIn(0f, scene.wind.clampMax)
        lastWindSample = scene.wind.sample(simTime, windScale, 0f)

        for (def in scene.springDefs) {
            val activeStage = scene.springActiveStage[def.id]
            if (activeStage != null && activeStage != i0 && activeStage != i1) continue
            val sp = springs[def.id] ?: continue
            val wSample = scene.wind.sample(simTime - def.windTimeLag, windScale, def.windPhaseShift)
            var target = wSample * def.windMul * (if (def.useStageSway) stageSway else 1f)
            if (def.oscAmp != 0f) {
                val oscAmp = if (def.stageSwayPow == 2f) stageFlutter else def.oscAmp
                val oscScale = def.oscWindBase + min(def.oscWindCap, windEff) * def.oscWindMul
                target += sin(simTime * def.oscFreq + def.oscPhase) * oscAmp * oscScale
            }
            if (def.osc2Amp != 0f) {
                val oscScale = def.oscWindBase + min(def.oscWindCap, windEff) * def.oscWindMul
                target += sin(simTime * def.osc2Freq + def.osc2Phase) * def.osc2Amp * oscScale
            }
            target = target.coerceIn(-def.targetClamp, def.targetClamp)
            var coupling = 0f
            val parent = def.parentId?.let { springs[it] }
            if (parent != null) {
                coupling = parent.acc * def.parentAccGain + parent.vel * def.parentVelGain
            }
            sp.prevVel = sp.vel
            sp.prevAngle = sp.angle
            val force = (target - sp.angle) * def.k - sp.vel * def.d - coupling
            sp.vel += force * dt
            sp.angle = (sp.angle + sp.vel * dt).coerceIn(def.clampMin, def.clampMax)
            sp.acc = (sp.vel - sp.prevVel) / max(0.004f, dt)
        }

        for (tip in inkDripTips.values) tip.weight = 0f

        // Step ember trails & drifting motes & star motes
        scene.particleConfigs.forEachIndexed { idx, cfg ->
            when (cfg.optString("kind")) {
                "ember_trails" -> {
                    val prog = ((clamped - 1f) / max(1f, (scene.stages.size - 1).toFloat())).coerceIn(0f, 1f)
                    val stageScale = 0.16f + 0.84f * prog.toDouble().pow(1.15).toFloat()
                    val targetEmbers = max(8, (cfg.optInt("count", 64) * stageScale).roundToInt())
                    if (Random.nextFloat() < 0.65f * stageScale && emberTrails.size < targetEmbers) {
                        spawnEmberTrail(cfg.optFloat("spawnX", 450f), cfg.optFloat("spawnY", 710f))
                    }
                    for (i in emberTrails.size - 1 downTo 0) {
                        val e = emberTrails[i]
                        e.px = e.x
                        e.py = e.y
                        e.life += dt * (if (emberTrails.size > targetEmbers + 6) 2.5f else 1f)
                        e.x += (e.vx + lastWindSample * 320f + sin(simTime * 3.4f + i * 1.7f) * 22f) * dt
                        e.y += e.vy * dt
                        if (e.life >= e.maxLife) emberTrails.removeAt(i)
                    }
                }
                "drifting_motes" -> {
                    val pool = particlePools[idx] ?: return@forEachIndexed
                    for (i in pool.size - 1 downTo 0) {
                        val m = pool[i]
                        m.life += dt
                        m.x += (m.vx + lastWindSample * 140f + sin(simTime * 1.6f + m.phase) * 10f) * dt
                        m.y += m.vy * dt
                        if (m.life >= m.maxLife) {
                            pool[i] = newDriftingMote()
                        }
                    }
                }
                "floating_star_motes" -> {
                    val pool = particlePools[idx] ?: return@forEachIndexed
                    for (m in pool) {
                        m.y += m.vy * dt
                        if (m.y > 1f) {
                            m.y = 0f
                            m.x = (Random.nextFloat() - 0.5f) * 0.85f
                        }
                    }
                }
            }
        }
    }

    fun render(
        c: Canvas,
        pack: RigSpritePack,
        stageProgress: Float,
    ) {
        val maxIdx = scene.stages.lastIndex
        val clamped = stageProgress.coerceIn(1f, scene.stages.size.toFloat())
        val i0 = (floor(clamped).toInt() - 1).coerceIn(0, maxIdx)
        val i1 = min(maxIdx, i0 + 1)
        val rawFrac = if (i0 == i1) 0f else clamped - (i0 + 1)
        val blend = if (scene.stageCrossfade == "smoothstep") smoothstep01(rawFrac) else rawFrac
        val st0 = scene.stages[i0]
        val st1 = scene.stages[i1]
        val fxMix = lerpF(st0.fxScale, st1.fxScale, blend)
        val plantHMix = lerpF(st0.plantH, st1.plantH, blend)

        deferredFront.clear()

        if (i0 == i1 || blend < 0.002f) {
            renderStageSlots(c, pack, st0, 1f, 1f, fxMix, setOf("base", "body", "lip", "front"))
            flushDeferredFront(c, pack)
        } else if (blend > 0.998f) {
            renderStageSlots(c, pack, st1, 1f, 1f, fxMix, setOf("base", "body", "lip", "front"))
            flushDeferredFront(c, pack)
        } else if (st0.baseKey == st1.baseKey) {
            val emerge1 = st1.emergeBase + (1f - st1.emergeBase) * blend
            renderStageSlots(c, pack, st0, 1f, 1f, fxMix, setOf("base"))
            renderStageSlots(c, pack, st0, 1f - blend, 1f, st0.fxScale, setOf("body"))
            renderStageSlots(c, pack, st1, blend, emerge1, st1.fxScale, setOf("body"))
            renderStageSlots(c, pack, st0, 1f, 1f, fxMix, setOf("lip"))
            flushDeferredFront(c, pack)
            renderStageSlots(c, pack, st0, 1f - blend, 1f, st0.fxScale, setOf("front"))
            renderStageSlots(c, pack, st1, blend, emerge1, st1.fxScale, setOf("front"))
        } else {
            val emerge1 = st1.emergeBase + (1f - st1.emergeBase) * blend
            renderStageSlots(c, pack, st0, 1f - blend, 1f, st0.fxScale, setOf("base", "body", "lip", "front"))
            flushDeferredFront(c, pack)
            renderStageSlots(c, pack, st1, blend, emerge1, st1.fxScale, setOf("base", "body", "lip", "front"))
            flushDeferredFront(c, pack)
        }

        renderInkDripsAndRipples(c)
        renderParticleSystems(c, clamped, fxMix, plantHMix)
    }

    private fun renderStageSlots(
        c: Canvas,
        pack: RigSpritePack,
        stage: GenericStage,
        alpha: Float,
        emergeScale: Float,
        fxScale: Float,
        slots: Set<String>,
    ) {
        if (alpha <= 0.003f) return
        for (node in stage.nodes) {
            val slot = node.optString("slot", "body")
            if (slot !in slots) continue
            renderNode(c, pack, node, alpha, emergeScale, fxScale)
        }
    }

    private fun flushDeferredFront(
        c: Canvas,
        pack: RigSpritePack,
    ) {
        for (dc in deferredFront) {
            renderAttachedNode(c, pack, dc.node, dc.wx, dc.wy, dc.wAng, dc.alpha, dc.emergeScale)
        }
        deferredFront.clear()
    }

    private fun evalBobOffset(node: JSONObject): Float {
        val amp = node.optFloat("bobAmp", 0f)
        if (amp == 0f) return 0f
        val freq = node.optFloat("bobFreq", 1f)
        val phase = node.optFloat("bobPhase", 0f)
        return when (node.optString("bobMode", "sin")) {
            "lev" -> -(0.5f - 0.5f * cos(simTime * freq + phase)) * amp
            else -> sin(simTime * freq + phase) * amp
        }
    }

    private fun renderNode(
        c: Canvas,
        pack: RigSpritePack,
        node: JSONObject,
        alpha: Float,
        emergeScale: Float,
        fxScale: Float,
        crownXf: BendTransform? = null,
    ) {
        val nodeAlpha = alpha * node.optFloat("alpha", 1f)
        if (nodeAlpha <= 0.003f) return
        val t = simTime
        val windEff = (lastWindScale * scene.wind.scaleMul).coerceIn(0f, scene.wind.clampMax)

        when (node.optString("type")) {
            "sprite" -> {
                val bmp = pack.bitmaps[node.optString("sprite")] ?: return
                val scaleEm = if (node.optBoolean("scaleWithEmerge", false)) emergeScale else 1f
                val w = node.optFloat("w") * scaleEm
                val h = node.optFloat("h") * scaleEm
                var x = node.optFloat("x")
                var y = node.optFloat("y") + evalBobOffset(node)
                if (crownXf != null && node.optString("attachMode") == "crown_dx") {
                    x += crownXf.crownDx * node.optFloat("dxMul", 0.35f)
                }
                var ang = node.optFloat("rot", 0f)
                val spId = node.optString("springId", "")
                if (spId.isNotEmpty()) {
                    ang += (springs[spId]?.angle ?: 0f) * node.optFloat("springMul", 1f)
                }
                val subId = node.optString("springSubId", "")
                if (subId.isNotEmpty()) {
                    ang -= (springs[subId]?.angle ?: 0f) * node.optFloat("springSubMul", 0f)
                }
                val rotSinAmp = node.optFloat("rotSinAmp", 0f)
                val rotWindMul = node.optFloat("rotWindMul", 0f)
                if (rotSinAmp != 0f || rotWindMul != 0f) {
                    ang += sin(t * node.optFloat("rotSinFreq", 1f) + node.optFloat("rotSinPhase", 0f)) * (rotSinAmp + windEff * rotWindMul)
                }
                var sx = 1f
                var sy = 1f
                val bAmp = node.optFloat("breathAmp", 0f)
                if (bAmp != 0f) {
                    val b = 1f + bAmp * sin(t * node.optFloat("breathFreq", 1.5f) + node.optFloat("breathPhase", 0f))
                    sx = b
                    sy = if (node.optBoolean("breathSquash", false)) 2f - b else b
                }
                var effAlpha = nodeAlpha
                val pFx = node.optFloat("pulseFxMul", -1f)
                if (pFx >= 0f) {
                    val pBase = node.optFloat("pulseBase", 0.7f)
                    val pAmp = node.optFloat("pulseAmp", 0.2f)
                    val pFreq = node.optFloat("pulseFreq", 2.4f)
                    val pPhase = node.optFloat("pulsePhase", 0f)
                    effAlpha = alpha * min(1f, (pBase + pAmp * sin(t * pFreq + pPhase)) * pFx)
                }
                drawSimpleSprite(
                    c = c,
                    bmp = bmp,
                    scratch = scratch,
                    cx = x,
                    cy = y,
                    w = w,
                    h = h,
                    ax = node.optFloat("ax", 0.5f),
                    ay = node.optFloat("ay", 0.5f),
                    angleRad = ang,
                    sx = sx,
                    sy = sy,
                    alpha = effAlpha,
                    additive = node.optBoolean("additive", false),
                )
            }

            "bend_sprite" -> {
                val bmp = pack.bitmaps[node.optString("sprite")] ?: return
                val scaleEm = if (node.optBoolean("scaleWithEmerge", false)) emergeScale else 1f
                val bFreq = node.optFloat("breathFreq", 0f)
                val bVal = if (bFreq != 0f) sin(t * bFreq) else 0f
                val nh = node.optFloat("h") * scaleEm * (1f + bVal * node.optFloat("breathH", 0f))
                val nw = node.optFloat("w") * scaleEm * (1f + bVal * node.optFloat("breathW", 0f))
                val spId = node.optString("springId", "")
                val theta = (springs[spId]?.angle ?: 0f) * node.optFloat("springMul", 1f)
                val rootFrac = node.optFloat("rootFrac", 0.78f)
                val crownFrac = node.optFloat("crownFrac", 0.48f)
                val slices = node.optInt("slices", 16)
                val bendDxMul = node.optFloat("bendDxMul", 0.52f)
                val bendDyMul = node.optFloat("bendDyMul", 0.25f)
                val bendMode = node.optString("bendMode", "smoothstep")
                val x = node.optFloat("x")
                val y = node.optFloat("y")
                val ax = node.optFloat("ax", 0.5f)
                val ay = node.optFloat("ay", 1f)
                val rot = node.optFloat("rot", 0f)

                val preChildren = node.optJSONArray("preCrownChildren")
                val xfPreview =
                    if (preChildren != null && preChildren.length() > 0) {
                        computeAndDraw3ZoneBentSprite(
                            c,
                            bmp,
                            scratch,
                            x,
                            y,
                            nw,
                            nh,
                            ax,
                            ay,
                            rot,
                            rootFrac,
                            crownFrac,
                            theta,
                            nodeAlpha,
                            slices,
                            bendDxMul,
                            bendDyMul,
                            bendMode,
                            drawNow = false,
                        )
                    } else {
                        null
                    }
                if (preChildren != null && xfPreview != null) {
                    renderChildArray(c, pack, preChildren, xfPreview, nodeAlpha, emergeScale, fxScale)
                }

                val xf =
                    computeAndDraw3ZoneBentSprite(
                        c,
                        bmp,
                        scratch,
                        x,
                        y,
                        nw,
                        nh,
                        ax,
                        ay,
                        rot,
                        rootFrac,
                        crownFrac,
                        theta,
                        nodeAlpha,
                        slices,
                        bendDxMul,
                        bendDyMul,
                        bendMode,
                        drawNow = true,
                    )

                val children = node.optJSONArray("children")
                if (children != null) {
                    renderChildArray(c, pack, children, xf, nodeAlpha, emergeScale, fxScale)
                }
            }

            "wave_strip" -> {
                val mode = node.optString("mode")
                val bmp = pack.bitmaps[node.optString("sprite")] ?: return
                when (mode) {
                    "vertical_smoke" -> {
                        val windShear = lastWindSample * node.optFloat("windShearMul", 0f)
                        drawVerticalWaveStrip(
                            c = c,
                            bmp = bmp,
                            scratch = scratch,
                            px = node.optFloat("x"),
                            py = node.optFloat("y"),
                            nw = node.optFloat("w"),
                            nh = node.optFloat("h"),
                            axFrac = node.optFloat("ax", 0.5f),
                            ayFrac = node.optFloat("ay", 0.5f),
                            rot = node.optFloat("rot", 0f),
                            flipX = node.optBoolean("flipX", false),
                            alpha = nodeAlpha,
                            waveAmp = node.optFloat("waveAmp", 9f),
                            waveFreq = node.optFloat("waveFreq", 4.8f),
                            speed = node.optFloat("speed", 1.2f),
                            phase = node.optFloat("phase", 0f),
                            t = t,
                            windShearPx = windShear,
                            slices = node.optInt("slices", 18),
                            driftAmpY = node.optFloat("driftAmpY", 0f),
                            breathAmp = node.optFloat("breathAmp", 0f),
                        )
                    }
                    "rising_plume" -> {
                        val period = node.optFloat("period", 6.4f)
                        val phOff = node.optFloat("phaseOffset", 0f)
                        val p = ((t / period) + phOff) % 1f
                        val fadeIn = min(1f, p / 0.22f)
                        val fadeOut = min(1f, (1f - p) / 0.34f)
                        val env = smoothstep01(fadeIn) * fadeOut
                        if (env <= 0.01f) return
                        val curW = node.optFloat("w", 100f) * (0.84f + 0.38f * p)
                        val curH = curW * bmp.height / bmp.width
                        val wb = lastWindSample * node.optFloat("windBiasMul", 7.5f)
                        val curX = node.optFloat("x") + wb * 40f * (p * p) + sin(t * 0.9f + phOff * 6.28f) * 10f * p
                        val curY = node.optFloat("y") - node.optFloat("riseDist", 135f) * p
                        drawVerticalWaveStrip(
                            c = c,
                            bmp = bmp,
                            scratch = scratch,
                            px = curX,
                            py = curY,
                            nw = curW,
                            nh = curH,
                            axFrac = 0.5f,
                            ayFrac = 0.5f,
                            rot = 0f,
                            flipX = node.optBoolean("flipX", false),
                            alpha = min(1f, nodeAlpha * env),
                            waveAmp = 8f,
                            waveFreq = 4.5f,
                            speed = 1.3f,
                            phase = phOff * 12f,
                            t = t,
                            windShearPx = 0f,
                            slices = node.optInt("slices", 12),
                        )
                    }
                    "horizontal_halo" -> {
                        val amp = node.optFloat("ampBase", 7.4f) + node.optFloat("ampWindMul", 3.8f) * windEff
                        val bob = evalBobOffset(node)
                        c.save()
                        c.translate(node.optFloat("x"), node.optFloat("y") + bob)
                        drawHorizontalWaveRibbon(
                            c = c,
                            bmp = bmp,
                            scratch = scratch,
                            nw = node.optFloat("w"),
                            nh = node.optFloat("h"),
                            dir = node.optFloat("dir", 1f),
                            ampPx = amp,
                            speed = node.optFloat("speed", 1.4f),
                            t = t,
                            alpha = nodeAlpha,
                            slices = node.optInt("slices", 44),
                        )
                        c.restore()
                    }
                    "pinned_curtain" -> {
                        val spId = node.optString("springId", "")
                        val angle = springs[spId]?.angle ?: 0f
                        val lx = node.optFloat("lx")
                        val ly = node.optFloat("ly")
                        val cw = node.optFloat("cw")
                        val ch = node.optFloat("ch")
                        val phase = node.optFloat("phase", 0f)
                        val amp = node.optFloat("amp", 1f)
                        val pinFrac = node.optFloat("pinFrac", 0.24f)
                        drawPinnedCurtainStrip(
                            c = c,
                            bmp = bmp,
                            scratch = scratch,
                            lx = lx,
                            ly = ly,
                            cw = cw,
                            ch = ch,
                            angle = angle,
                            phase = phase,
                            amp = amp,
                            windStr = windEff,
                            pinFrac = pinFrac,
                            t = t,
                            alpha = nodeAlpha,
                            strips = node.optInt("strips", 12),
                        )
                        node.optJSONArray("stars")?.forEachObject { _, st ->
                            val sx0 = st.optFloat("sx0")
                            val sy0 = st.optFloat("sy0")
                            val uStar = ((sy0 - ly) / max(1f, ch)).coerceIn(0f, 1f)
                            val (sdx, sdy) = evalPinnedCurtainOffset(uStar, ch, angle, phase, amp, windEff, pinFrac, t)
                            val tw = 0.5f + 0.5f * sin(t * st.optFloat("freq", 2.1f) + st.optFloat("phase", 0f))
                            val starA = nodeAlpha * (0.20f + 0.80f * tw.toDouble().pow(2.2).toFloat()) * st.optFloat("fx", 1f)
                            val starR = st.optFloat("baseR", 4f) * (0.75f + 0.45f * tw)
                            drawFourPointStarFx(
                                c = c,
                                scratch = scratch,
                                x = sx0 + sdx,
                                y = sy0 + sdy,
                                radius = starR,
                                alpha = starA,
                                rgbCore = (255 shl 16) or (251 shl 8) or 226,
                                rgbHalo = (248 shl 16) or (214 shl 8) or 120,
                                withHalo = true,
                                additive = false,
                            )
                        }
                    }
                }
            }

            "radial_glow" -> {
                var x = node.optFloat("x")
                val y = node.optFloat("y") + evalBobOffset(node)
                if (crownXf != null && node.optString("attachMode") == "crown_dx") {
                    x += crownXf.crownDx * node.optFloat("dxMul", 0.35f)
                }
                val spId = node.optString("springId", "")
                if (spId.isNotEmpty()) {
                    val ang = springs[spId]?.angle ?: 0f
                    x += sin(ang) * node.optFloat("springSinDxMul", 0f) + ang * node.optFloat("springLinearDxMul", 0f)
                }
                val pulse =
                    evalGlowPulse(
                        simTime = t,
                        timeScale = scene.timeScale,
                        mode = node.optString("glowMode", "none"),
                        durationSec = scene.glow.durationSec,
                        gapSec = scene.glow.gapSec,
                        strength = scene.glow.strength,
                        freq = node.optFloat("freq", 2f),
                        phase = node.optFloat("phase", 0f),
                        baseLevel = node.optFloat("baseLevel", 1f),
                        ampLevel = node.optFloat("ampLevel", 0f),
                    )
                val effAlpha = min(1f, nodeAlpha * pulse)
                drawRadialGlowFx(
                    c = c,
                    scratch = scratch,
                    cx = x,
                    cy = y,
                    rx = node.optFloat("rx", 60f),
                    ry = node.optFloat("ry", 60f),
                    alpha = effAlpha,
                    rgbStops = node.optIntArray("rgbStops"),
                    alphaStops = node.optFloatArray("alphaStops"),
                    posStops = node.optFloatArray("posStops"),
                    additive = node.optBoolean("additive", false),
                )
            }

            "four_point_star" -> {
                var x = node.optFloat("x")
                val y = node.optFloat("y") + evalBobOffset(node)
                if (crownXf != null && node.optString("attachMode") == "crown_dx") {
                    x += crownXf.crownDx * node.optFloat("dxMul", 0.35f)
                }
                val mode = node.optString("glowMode", "twinkle")
                val baseR = node.optFloat("radius", 12f)
                val finalAlpha: Float
                val finalR: Float
                if (mode == "envelope_raw") {
                    val realT = t / max(0.05f, scene.timeScale)
                    val env = crucGlowEnvelope(realT, scene.glow.durationSec, scene.glow.gapSec)
                    if (env < 0.02f) return
                    finalAlpha = nodeAlpha * env * scene.glow.strength
                    finalR = baseR * (node.optFloat("radiusBase", 0.55f) + node.optFloat("radiusAmp", 0.45f) * env)
                } else {
                    val tw = 0.5f + 0.5f * sin(t * node.optFloat("twinkleFreq", 2f) + node.optFloat("twinklePhase", 0f))
                    val twPow = tw.toDouble().pow(node.optFloat("twinklePow", 2f).toDouble()).toFloat()
                    finalAlpha = nodeAlpha * (node.optFloat("twinkleBase", 0.25f) + node.optFloat("twinkleAmp", 0.75f) * twPow)
                    finalR = baseR * (node.optFloat("radiusBase", 0.78f) + node.optFloat("radiusAmp", 0.38f) * tw)
                }
                drawFourPointStarFx(
                    c = c,
                    scratch = scratch,
                    x = x,
                    y = y,
                    radius = finalR,
                    alpha = finalAlpha,
                    rgbCore = node.optInt("rgbCore", 0xFFFAD7),
                    rgbHalo = node.optInt("rgbHalo", 0xF8D678),
                    withHalo = node.optBoolean("withHalo", false),
                    additive = node.optBoolean("additive", false),
                )
            }

            "solar_rays" -> {
                val pulse =
                    evalGlowPulse(
                        simTime = t,
                        timeScale = scene.timeScale,
                        mode = node.optString("glowMode", "none"),
                        durationSec = scene.glow.durationSec,
                        gapSec = scene.glow.gapSec,
                        strength = scene.glow.strength,
                        freq = node.optFloat("freq", 2f),
                        phase = node.optFloat("phase", 0f),
                        baseLevel = node.optFloat("baseLevel", 1f),
                        ampLevel = node.optFloat("ampLevel", 0f),
                    )
                drawSolarRaysFx(
                    c = c,
                    scratch = scratch,
                    cx = node.optFloat("x"),
                    cy = node.optFloat("y") + evalBobOffset(node),
                    maxR = node.optFloat("maxR", 235f),
                    t = t,
                    alpha = min(1f, nodeAlpha * pulse),
                    rays = node.optInt("rays", 10),
                )
            }

            "orbital_ring" -> {
                drawOrbitalRing3DFx(
                    c = c,
                    scratch = scratch,
                    cx = node.optFloat("x"),
                    cy = node.optFloat("y") + evalBobOffset(node),
                    rx = node.optFloat("rx", 115f),
                    ry = node.optFloat("ry", 48f),
                    tilt = node.optFloat("tilt", -0.35f),
                    thick = node.optFloat("thick", 18f),
                    tSec = t * node.optFloat("timeMul", 1f) + node.optFloat("timeOff", 0f),
                    isFront = node.optBoolean("isFront", true),
                    alpha = nodeAlpha,
                    dir = node.optFloat("dir", 1f),
                )
            }

            "orbital_sprites" -> {
                val arr = node.optJSONArray("orbiters") ?: return
                val isFront = node.optBoolean("isFront", true)
                val rx = node.optFloat("rx")
                val ry = node.optFloat("ry")
                val tilt = node.optFloat("tilt", -0.25f)
                val haloBobY = sin(t * 1.35f) * 4.5f
                val haloDriftX = cos(t * 0.95f) * 4.0f
                val haloTilt = sin(t * 1.05f) * 0.018f
                val haloPulseX = 1f + 0.014f * sin(t * 1.6f)
                val haloPulseY = 0.78f * (1f + 0.018f * cos(t * 1.6f))
                c.save()
                c.translate(node.optFloat("x") + haloDriftX, node.optFloat("y") + haloBobY)
                c.rotate(haloTilt * RIG_RAD_TO_DEG)
                c.scale(haloPulseX, haloPulseY)
                arr.forEachObject { _, o ->
                    val ang = o.optFloat("a0") + t * o.optFloat("speed", 0.15f) * (0.75f + 0.45f * windEff)
                    val s = sin(ang)
                    if ((s >= 0f) != isFront) return@forEachObject
                    val ex = cos(ang) * rx * o.optFloat("radScale", 1f)
                    val ey = s * ry * o.optFloat("radScale", 1f) + o.optFloat("yJitter", 0f)
                    val ox = ex * cos(tilt) - ey * sin(tilt)
                    val oy = ex * sin(tilt) + ey * cos(tilt)
                    val dim = pack.bitmaps[o.optString("sprite")] ?: return@forEachObject
                    val sc = o.optFloat("size", 12f) / max(dim.width, dim.height)
                    scratch.bmpPaint.setAlphaUnit(nodeAlpha * if (isFront) 0.92f else 0.62f)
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
                        scratch.bmpPaint,
                        scratch.srcRect,
                        scratch.dstRect,
                    )
                }
                c.restore()
            }

            "flame_lick" -> {
                drawFlameLickFx(
                    c = c,
                    scratch = scratch,
                    x = node.optFloat("x"),
                    y = node.optFloat("y"),
                    w = node.optFloat("w", 14f),
                    h = node.optFloat("h", 34f),
                    t = t,
                    phase = node.optFloat("phase", 0f),
                    alpha = nodeAlpha,
                    windBias = lastWindSample * node.optFloat("windBiasMul", 7.5f),
                )
            }

            "caustics" -> {
                val cx = node.optFloat("cx")
                val cy = node.optFloat("cy")
                val rx = node.optFloat("rx")
                val ry = node.optFloat("ry")
                val sh = 0.24f + 0.14f * sin(t * 2.2f)
                scratch.fxPaint.shader = null
                scratch.fxPaint.color = AndroidColor.argb(((nodeAlpha * sh) * 255f).toInt().coerceIn(0, 255), 200, 248, 255)
                scratch.dstRect.set(cx - rx, cy - ry, cx + rx, cy + ry)
                c.drawOval(scratch.dstRect, scratch.fxPaint)
                val rp = (t * 0.45f) % 1f
                val rrx = rx * (0.25f + 0.65f * rp)
                val rry = ry * (0.25f + 0.65f * rp)
                val rcx = cx + sin(t * 0.7f) * 4f
                scratch.strokePaint.color =
                    AndroidColor.argb(((nodeAlpha * (1f - rp) * 0.55f) * 255f).toInt().coerceIn(0, 255), 230, 252, 255)
                scratch.strokePaint.strokeWidth = 1.5f
                scratch.dstRect.set(rcx - rrx, cy - rry, rcx + rrx, cy + rry)
                c.drawOval(scratch.dstRect, scratch.strokePaint)
            }

            "lapping_foam" -> {
                val baseX = node.optFloat("baseX")
                val baseBot = node.optFloat("baseBot")
                val scale = node.optFloat("scale", 1f)
                val lap = 0.24f + 0.16f * sin(t * 2.1f)
                scratch.strokePaint.color = AndroidColor.argb(((nodeAlpha * lap) * 255f).toInt().coerceIn(0, 255), 230, 253, 255)
                scratch.strokePaint.strokeWidth = 2.4f
                val r1 = 48f * scale
                val cx1 = baseX - 185f * scale
                val cy1 = baseBot - 52f * scale + sin(t * 2.1f) * 2.5f
                scratch.dstRect.set(cx1 - r1, cy1 - r1, cx1 + r1, cy1 + r1)
                c.drawArc(scratch.dstRect, 11.5f, 66f, false, scratch.strokePaint)
                val r2 = 52f * scale
                val cx2 = baseX + 195f * scale
                val cy2 = baseBot - 56f * scale + cos(t * 1.9f) * 2.5f
                scratch.dstRect.set(cx2 - r2, cy2 - r2, cx2 + r2, cy2 + r2)
                c.drawArc(scratch.dstRect, 100f, 66f, false, scratch.strokePaint)
            }

            "coastal_mist" -> {
                val baseX = node.optFloat("baseX")
                val baseBot = node.optFloat("baseBot")
                val scale = node.optFloat("scale", 1f)
                val wisps =
                    arrayOf(
                        floatArrayOf(-175f, -26f, 68f, 14f, 0.45f, 0f),
                        floatArrayOf(155f, -22f, 74f, 15f, 0.38f, 2.1f),
                        floatArrayOf(0f, -12f, 95f, 13f, 0.32f, 4.0f),
                    )
                for (m in wisps) {
                    val dx = sin(t * m[4] + m[5]) * 22f * scale
                    val pulse = 0.14f + 0.08f * sin(t * 0.9f + m[5])
                    drawRadialGlowFx(
                        c = c,
                        scratch = scratch,
                        cx = baseX + m[0] * scale + dx,
                        cy = baseBot + m[1] * scale,
                        rx = m[2] * scale,
                        ry = m[3] * scale,
                        alpha = nodeAlpha * pulse,
                        rgbStops = intArrayOf(0xD2F8FF, 0x9BE2F0, 0x9BE2F0),
                        alphaStops = floatArrayOf(0.85f, 0.35f, 0f),
                        posStops = floatArrayOf(0f, 0.6f, 1f),
                        additive = false,
                    )
                }
            }

            "water_ripples" -> {
                val cx = node.optFloat("cx")
                val cy = node.optFloat("cy")
                val bw = node.optFloat("bw", 450f)
                val ws = node.optFloat("waterScale", 1f)
                scratch.strokePaint.strokeWidth = 1.6f
                node.optJSONArray("ripples")?.forEachObject { _, r ->
                    val p = (t * 0.26f + r.optFloat("ph")) % 1f
                    val fade = sin(p * PI.toFloat()) * 0.26f * nodeAlpha
                    if (fade < 0.01f) return@forEachObject
                    val rx = bw * (r.optFloat("rx") * 0.42f + p * 0.07f) * ws
                    val ry = rx * 0.16f
                    val ox = r.optFloat("ox")
                    val oy = r.optFloat("oy")
                    scratch.strokePaint.color = AndroidColor.argb((fade * 255f).toInt().coerceIn(0, 255), 210, 232, 238)
                    scratch.dstRect.set(cx + ox - rx, cy + oy - ry, cx + ox + rx, cy + oy + ry)
                    c.drawOval(scratch.dstRect, scratch.strokePaint)
                }
            }

            "moss_specks" -> {
                val fxA = node.optFloat("fxAlpha", 1f)
                if (fxA <= 0.01f) return
                val seed = node.optInt("seed", 6001)
                val total = node.optInt("count", 26)
                val specks =
                    mossSpeckCache.getOrPut(seed) {
                        List(total) { i ->
                            val rng = Random(seed + i)
                            MossSpeckItem(
                                nx = 0.16f + rng.nextFloat() * 0.68f,
                                ny = 0.34f + rng.nextFloat() * 0.34f,
                                r = 1.5f + rng.nextFloat() * 2.2f,
                                ph = rng.nextFloat() * (2f * PI.toFloat()),
                                sp = 1.2f + rng.nextFloat() * 1.4f,
                                warm = i % 2 == 0,
                            )
                        }
                    }
                val bx = node.optFloat("x")
                val by = node.optFloat("y")
                val bw = node.optFloat("w")
                val bh = node.optFloat("h")
                val count = max(6, (specks.size * min(1f, fxA)).roundToInt())
                for (i in 0 until count) {
                    val sp = specks[i]
                    val tw = 0.35f + 0.65f * (0.5f + 0.5f * sin(t * sp.sp + sp.ph))
                    val a = tw * min(1f, fxA) * 0.85f * nodeAlpha
                    val rad = max(2f, sp.r * (0.9f + 0.25f * tw) * 3.4f)
                    val rgbs =
                        if (sp.warm) {
                            intArrayOf(0xFFFAD2, 0xF6E08A, 0xF6E08A)
                        } else {
                            intArrayOf(0xEBF8FF, 0xA5D4FF, 0xA5D4FF)
                        }
                    drawRadialGlowFx(
                        c,
                        scratch,
                        bx + sp.nx * bw,
                        by + sp.ny * bh,
                        rad,
                        rad,
                        a,
                        rgbs,
                        floatArrayOf(1f, 0.45f, 0f),
                        floatArrayOf(0f, 0.45f, 1f),
                        false,
                    )
                }
            }
            "three_zone_bend" -> {
                val bmp = pack.bitmaps[node.optString("sprite")] ?: return
                val px0 = node.optFloat("px0")
                val py0 = node.optFloat("py0")
                val pw = node.optFloat("pw")
                val ph = node.optFloat("ph")
                val rootFrac = node.optFloat("rootFrac", 0.78f)
                val crownFrac = node.optFloat("crownFrac", 0.22f)
                val slices = node.optInt("slices", 16).coerceAtLeast(4)
                val spId = node.optString("spring", "sway")
                val theta = (springs[spId]?.angle ?: 0f) * node.optFloat("swayMul", 1f)
                draw3ZoneBentBitmap(c, bmp, px0, py0, pw, ph, rootFrac, crownFrac, theta, slices, nodeAlpha, additive = false)
                val conduitKey = node.optString("conduitSprite", "")
                val conduitFx = node.optFloat("fxScale", fxScale)
                if (conduitKey.isNotEmpty() && conduitFx > 0.01f) {
                    val mask = pack.bitmaps[conduitKey]
                    if (mask != null) {
                        val stIdx = node.optInt("stageIndex", 0)
                        val waves = node.optInt("conduitWaves", 1)
                        val humRgb = rgbFromJson(node.optJSONArray("conduitHumRgb"), 90, 232, 255)
                        val waveRgb = rgbFromJson(node.optJSONArray("conduitWaveRgb"), 215, 252, 255)
                        val cBuf = buildConduitOverlay(conduitKey, mask, stIdx, waves, conduitFx, humRgb, waveRgb)
                        val cAlpha = nodeAlpha * node.optFloat("conduitAlpha", 0.88f)
                        draw3ZoneBentBitmap(c, cBuf, px0, py0, pw, ph, rootFrac, crownFrac, theta, slices, cAlpha, additive = true)
                    }
                }
            }
            "bend_radial_glow" -> {
                val px0 = node.optFloat("px0")
                val py0 = node.optFloat("py0")
                val pw = node.optFloat("pw")
                val ph = node.optFloat("ph")
                val rootFrac = node.optFloat("rootFrac", 0.78f)
                val crownFrac = node.optFloat("crownFrac", 0.22f)
                val rootY = py0 + ph * rootFrac
                val crownY = py0 + ph * crownFrac
                val spId = node.optString("spring", "sway")
                val theta = (springs[spId]?.angle ?: 0f) * node.optFloat("swayMul", 1f)
                val ayW = py0 + ph * node.optFloat("any", 0.2f)
                val axW = px0 + pw * node.optFloat("anx", 0.5f) + bendPosDx(ayW, rootY, crownY, theta)
                val stIdx = node.optInt("stageIndex", 0)
                val pulse = 0.84f + 0.16f * sin(t * 2.4f + stIdx)
                val rad = max(4f, ph * node.optFloat("ar", 0.15f) * 0.72f * pulse)
                val aCore = min(0.55f, 0.34f * node.optFloat("fxScale", fxScale) * nodeAlpha)
                if (aCore > 0.01f) {
                    val coreRgb = rgbFromJson(node.optJSONArray("coreRgb"), 145, 245, 255)
                    val midRgb = rgbFromJson(node.optJSONArray("midRgb"), 92, 224, 255)
                    drawRadialGlowFx(
                        c,
                        scratch,
                        axW,
                        ayW,
                        rad,
                        rad,
                        aCore,
                        intArrayOf(coreRgb, midRgb, midRgb),
                        floatArrayOf(1f, 0.45f, 0f),
                        floatArrayOf(0f, 0.45f, 1f),
                        false,
                    )
                }
            }
            "orbit_ring_sprites" -> {
                val count = node.optInt("count", 0)
                val fxM = node.optFloat("fxScale", fxScale) * nodeAlpha
                if (count <= 0 || fxM <= 0.01f) return
                val isFront = node.optBoolean("front", true)
                val px0 = node.optFloat("px0")
                val py0 = node.optFloat("py0")
                val pw = node.optFloat("pw")
                val ph = node.optFloat("ph")
                val rootY = py0 + ph * node.optFloat("rootFrac", 0.8f)
                val crownY = py0 + ph * node.optFloat("crownFrac", 0.25f)
                val spId = node.optString("spring", "sway")
                val theta = (springs[spId]?.angle ?: 0f) * node.optFloat("swayMul", 1f)
                val orbitY = py0 + ph * node.optFloat("orbitYFrac", 0.37f)
                val cx = node.optFloat("moundCx", 450f) + bendPosDx(orbitY, rootY, crownY, theta)
                val tilt = node.optFloat("baseTilt", -0.24f) + bendPosAng(orbitY, rootY, crownY, theta) * node.optFloat("tiltGain", 0.85f)
                val cosTilt = cos(tilt)
                val sinTilt = sin(tilt)
                val rx = pw * node.optFloat("rxFrac", 0.44f)
                val ry = pw * node.optFloat("ryFrac", 0.14f)
                val ringRgb = rgbFromJson(node.optJSONArray("ringRgb"), 125, 236, 255)
                val ringA = (node.optFloat("ringAlpha", if (isFront) 0.48f else 0.26f) * min(1.2f, fxM)).coerceIn(0f, 1f)
                orbitPath.reset()
                var penDown = false
                val steps = 64
                for (i in 0..steps) {
                    val a = (i.toFloat() / steps) * (2f * PI.toFloat())
                    val inPass = (sin(a) >= 0f) == isFront
                    if (!inPass) {
                        penDown = false
                        continue
                    }
                    val lx = cos(a) * rx
                    val ly = sin(a) * ry
                    val wx = cx + lx * cosTilt - ly * sinTilt
                    val wy = orbitY + lx * sinTilt + ly * cosTilt
                    if (!penDown) {
                        orbitPath.moveTo(wx, wy)
                        penDown = true
                    } else {
                        orbitPath.lineTo(wx, wy)
                    }
                }
                scratch.strokePaint.color =
                    AndroidColor.argb(
                        (ringA * 255f).toInt().coerceIn(0, 255),
                        AndroidColor.red(ringRgb),
                        AndroidColor.green(ringRgb),
                        AndroidColor.blue(ringRgb),
                    )
                scratch.strokePaint.strokeWidth = node.optFloat("ringWidth", if (isFront) 3.2f else 2.2f)
                c.drawPath(orbitPath, scratch.strokePaint)

                val keysArr = node.optJSONArray("spriteKeys") ?: return
                if (keysArr.length() == 0) return
                val spin = t * node.optFloat("spinSpeed", 0.42f)
                val baseSz = node.optFloat("spriteSize", 23f)
                val spAlpha = nodeAlpha * node.optFloat("spriteAlpha", if (isFront) 0.98f else 0.84f)
                scratch.bmpPaint.setAlphaUnit(spAlpha)
                for (k in 0 until count) {
                    val a = (k.toFloat() / count) * (2f * PI.toFloat()) + spin
                    val sa = sin(a)
                    if ((sa >= 0f) != isFront) continue
                    val lx = cos(a) * rx
                    val ly = sa * ry
                    val wx = cx + lx * cosTilt - ly * sinTilt
                    val wy = orbitY + lx * sinTilt + ly * cosTilt
                    val sz = baseSz * (0.78f + 0.36f * (sa * 0.5f + 0.5f))
                    val bmp = pack.bitmaps[keysArr.optString(k % keysArr.length())] ?: continue
                    drawBitmapPart(
                        c,
                        bmp,
                        0,
                        0,
                        bmp.width,
                        bmp.height,
                        wx - sz * 0.5f,
                        wy - sz * 0.5f,
                        sz,
                        sz,
                        scratch.bmpPaint,
                        scratch.srcRect,
                        scratch.dstRect,
                    )
                }
            }
        }
    }

    private fun bendPosDx(
        yWorld: Float,
        rootY: Float,
        crownY: Float,
        theta: Float,
    ): Float {
        val flexH = max(1f, rootY - crownY)
        if (yWorld >= rootY) return 0f
        if (yWorld >= crownY) {
            val u = (rootY - yWorld) / flexH
            return 0.5f * flexH * theta * u * u
        }
        val dxC = 0.5f * flexH * theta
        val dyC = crownY - yWorld
        return dxC + dyC * sin(theta)
    }

    private fun bendPosAng(
        yWorld: Float,
        rootY: Float,
        crownY: Float,
        theta: Float,
    ): Float {
        val flexH = max(1f, rootY - crownY)
        if (yWorld >= rootY) return 0f
        if (yWorld >= crownY) return theta * ((rootY - yWorld) / flexH)
        return theta
    }

    private fun draw3ZoneBentBitmap(
        c: Canvas,
        bmp: Bitmap,
        px0: Float,
        py0: Float,
        pw: Float,
        ph: Float,
        rootFrac: Float,
        crownFrac: Float,
        theta: Float,
        slices: Int,
        alpha: Float,
        additive: Boolean,
    ) {
        if (alpha <= 0.005f) return
        val paint = if (additive) scratch.addBmpPaint else scratch.bmpPaint
        paint.setAlphaUnit(alpha)
        val sw = bmp.width
        val sh = bmp.height
        val syRoot = sh * rootFrac
        val syCrown = sh * crownFrac
        val rootY = py0 + ph * rootFrac
        val crownY = py0 + ph * crownFrac

        // 1. Static root zone (zero soil sway)
        val rootSyInt = syRoot.toInt().coerceIn(0, sh - 1)
        drawBitmapPart(
            c,
            bmp,
            0,
            rootSyInt,
            sw,
            (sh - rootSyInt).coerceAtLeast(1),
            px0,
            rootY,
            pw,
            ph * (1f - rootFrac),
            paint,
            scratch.srcRect,
            scratch.dstRect,
        )

        // 2. Flex stem zone (16 parabolic slices)
        val srcSpan = syRoot - syCrown
        val dstSpan = rootY - crownY
        for (i in 0 until slices) {
            val f0 = i.toFloat() / slices
            val f1 = (i + 1).toFloat() / slices
            val s0 = (syCrown + srcSpan * f0).toInt().coerceIn(0, sh - 1)
            val sH = max(1, (srcSpan * (f1 - f0) + 1.5f).roundToInt()).coerceAtMost(sh - s0)
            val d0 = crownY + dstSpan * f0
            val dH = dstSpan * (f1 - f0) + 1.2f
            val midY = d0 + dH * 0.5f
            val dx = bendPosDx(midY, rootY, crownY, theta)
            val ang = bendPosAng(midY, rootY, crownY, theta)
            c.save()
            c.translate(px0 + pw * 0.5f + dx, midY)
            c.rotate(ang * 180f / PI.toFloat())
            drawBitmapPart(c, bmp, 0, s0, sw, sH, -pw * 0.5f, -dH * 0.5f, pw, dH, paint, scratch.srcRect, scratch.dstRect)
            c.restore()
        }

        // 3. Crown zone
        val dxC = bendPosDx(crownY, rootY, crownY, theta)
        val angC = bendPosAng(crownY, rootY, crownY, theta)
        val crownSh = (syCrown + 2f).roundToInt().coerceIn(1, sh)
        c.save()
        c.translate(px0 + pw * 0.5f + dxC, crownY)
        c.rotate(angC * 180f / PI.toFloat())
        drawBitmapPart(
            c,
            bmp,
            0,
            0,
            sw,
            crownSh,
            -pw * 0.5f,
            -ph * crownFrac,
            pw,
            ph * crownFrac + 1.5f,
            paint,
            scratch.srcRect,
            scratch.dstRect,
        )
        c.restore()
    }

    private fun buildConduitOverlay(
        key: String,
        mask: Bitmap,
        stIdx: Int,
        numWaves: Int,
        fxMult: Float,
        humRgb: Int,
        waveRgb: Int,
    ): Bitmap {
        val pair =
            conduitBuffers.getOrPut(key) {
                val b = Bitmap.createBitmap(mask.width, mask.height, Bitmap.Config.ARGB_8888)
                b to Canvas(b)
            }
        val buf = pair.first
        val bctx = pair.second
        val w = buf.width.toFloat()
        val h = buf.height.toFloat()
        bctx.drawColor(0, PorterDuff.Mode.CLEAR)

        conduitPaint.xfermode = null
        conduitPaint.shader = null
        conduitPaint.alpha = 255
        bctx.drawBitmap(mask, 0f, 0f, conduitPaint)

        conduitPaint.xfermode = xferSrcIn
        val hum = (0.24f + 0.14f * sin(simTime * 2.2f + stIdx * 0.6f)) * fxMult
        conduitPaint.color =
            AndroidColor.argb(
                (hum.coerceIn(0f, 1f) * 255f).toInt(),
                AndroidColor.red(humRgb),
                AndroidColor.green(humRgb),
                AndroidColor.blue(humRgb),
            )
        bctx.drawRect(0f, 0f, w, h, conduitPaint)

        conduitPaint.xfermode = xferSrcAtop
        val waveAlpha = (min(1f, 0.92f * fxMult) * 255f).toInt().coerceIn(0, 255)
        val wr = AndroidColor.red(waveRgb)
        val wg = AndroidColor.green(waveRgb)
        val wb = AndroidColor.blue(waveRgb)
        val hr = AndroidColor.red(humRgb)
        val hg = AndroidColor.green(humRgb)
        val hb = AndroidColor.blue(humRgb)
        for (k in 0 until numWaves) {
            val raw = (simTime * 0.42f + k * 0.5f) % 1.32f
            val p = 1.15f - if (raw < 0f) raw + 1.32f else raw
            val yPos = p * h
            val bandH = h * 0.18f
            conduitPaint.shader =
                LinearGradient(
                    0f,
                    yPos - bandH,
                    0f,
                    yPos + bandH,
                    intArrayOf(
                        AndroidColor.argb(0, hr, hg, hb),
                        AndroidColor.argb(waveAlpha, wr, wg, wb),
                        AndroidColor.argb(0, hr, hg, hb),
                    ),
                    floatArrayOf(0f, 0.5f, 1f),
                    Shader.TileMode.CLAMP,
                )
            bctx.drawRect(0f, yPos - bandH, w, yPos + bandH, conduitPaint)
        }
        conduitPaint.shader = null
        conduitPaint.xfermode = null
        return buf
    }

    private fun rgbFromJson(
        arr: JSONArray?,
        r: Int,
        g: Int,
        b: Int,
    ): Int =
        if (arr != null && arr.length() >= 3) {
            AndroidColor.rgb(arr.optInt(0, r), arr.optInt(1, g), arr.optInt(2, b))
        } else {
            AndroidColor.rgb(r, g, b)
        }

    private fun renderChildArray(
        c: Canvas,
        pack: RigSpritePack,
        arr: JSONArray,
        xf: BendTransform,
        alpha: Float,
        emergeScale: Float,
        fxScale: Float,
    ) {
        arr.forEachObject { _, child ->
            val attach = child.optString("attachMode", "crown_canvas")
            when (attach) {
                "crown_canvas" -> {
                    c.save()
                    xf.applyCrownToCanvas(c)
                    renderNode(c, pack, child, alpha, emergeScale, fxScale, xf)
                    c.restore()
                }
                "crown_dx" -> {
                    renderNode(c, pack, child, alpha, emergeScale, fxScale, xf)
                }
                "crown_uv" -> {
                    renderCrownUvChild(c, pack, child, xf, alpha)
                }
                "bend_point" -> {
                    val (wx, wy, wAng) = xf.evalNormalizedPoint(child.optFloat("nx"), child.optFloat("ny"))
                    if (child.optString("slot", "body") == "front") {
                        deferredFront.add(DeferredChild(child, wx, wy, wAng, alpha, emergeScale))
                    } else {
                        renderAttachedNode(c, pack, child, wx, wy, wAng, alpha, emergeScale)
                    }
                }
            }
        }
    }

    private fun renderCrownUvChild(
        c: Canvas,
        pack: RigSpritePack,
        child: JSONObject,
        xf: BendTransform,
        alpha: Float,
    ) {
        val t = simTime
        when (child.optString("type")) {
            "jelly_sprite" -> {
                val jim = pack.bitmaps[child.optString("sprite")] ?: return
                val (hx, hy) = xf.mapCrownUv(child.optFloat("u"), child.optFloat("v"))
                val jh = (xf.nh * 0.825f) * child.optFloat("hFrac", 0.25f)
                val jw = jim.width * (jh / jim.height)
                val phase = child.optFloat("phase", 0f)
                val jAlpha = child.optFloat("alpha", 0.9f)
                val px = child.optFloat("px", 0.5f)
                val py = child.optFloat("py", 0.01f)
                val pulse = 1f + 0.036f * sin(t * 2.1f + phase)
                val bobY = sin(t * 1.45f + phase) * 3.8f
                val ang = springs[child.optString("springId")]?.angle ?: 0f

                c.save()
                c.translate(hx, hy)
                c.rotate(ang * RIG_RAD_TO_DEG)
                val bellX = (0.5f - px) * jw
                val bellY = jh * 0.34f + bobY
                val glowR = jw * 0.78f
                val glowA = (0.20f + 0.14f * sin(t * 2.1f + phase)) * jAlpha * alpha
                drawRadialGlowFx(
                    c,
                    scratch,
                    bellX,
                    bellY,
                    glowR,
                    glowR,
                    glowA,
                    intArrayOf(0xAFE1FF, 0x82AFFF, 0x82AFFF),
                    floatArrayOf(0.95f, 0.45f, 0f),
                    floatArrayOf(0f, 0.55f, 1f),
                    false,
                )
                c.scale(pulse, 2f - pulse)
                scratch.bmpPaint.setAlphaUnit(alpha * jAlpha)
                drawBitmapPart(
                    c,
                    jim,
                    0,
                    0,
                    jim.width,
                    jim.height,
                    -px * jw,
                    -py * jh + bobY,
                    jw,
                    jh,
                    scratch.bmpPaint,
                    scratch.srcRect,
                    scratch.dstRect,
                )
                c.restore()
            }

            "crown_motes" -> {
                val count = child.optInt("count", 8)
                val uOff = child.optFloat("uOff", 0f)
                val uSpan = child.optFloat("uSpan", 1f)
                val vOff = child.optFloat("vOff", 0f)
                val vSpan = child.optFloat("vSpan", 1f)
                val alphaMul = child.optFloat("alphaMul", 0.8f)
                val radMul = child.optFloat("radiusMul", 2f)
                val drift = child.optBoolean("drift", false)
                scratch.fxPaint.shader = null
                for (i in 0 until count) {
                    val m = crownMotes[i % crownMotes.size]
                    val glow = 0.22f + 0.78f * (0.5f + 0.5f * sin(t * m.sp + m.ph)).pow(2f)
                    val u = if (drift) m.u + 0.015f * sin(t * 0.7f + m.ph) else uOff + m.u * uSpan
                    val v = if (drift) m.v + 0.018f * cos(t * 0.9f + m.ph) else vOff + m.v * vSpan
                    val (px, py) = xf.mapCrownUv(u, v)
                    scratch.fxPaint.color =
                        AndroidColor.argb(((alpha * glow * alphaMul) * 255f).toInt().coerceIn(0, 255), if (m.tint) 185 else 135, 244, 255)
                    c.drawCircle(px, py, m.r * radMul, scratch.fxPaint)
                }
            }

            "drip_point" -> {
                val key = child.optString("key")
                val dim = pack.bitmaps[child.optString("sprite")] ?: return
                val st =
                    spriteDrips.getOrPut(key) {
                        SpriteDripState(
                            isFall = child.optBoolean("initFall", false),
                            timer = child.optFloat("initTimer", 0f),
                            swellDur = child.optFloat("swellDur", 1.85f),
                        )
                    }
                val floorY = child.optFloat("floorY", 791f)
                val gravity = child.optFloat("gravity", 420f)
                val baseSc = child.optFloat("size", 14f) / dim.height
                if (!st.isFall) {
                    val (lx, ly) = xf.mapCrownUv(child.optFloat("u"), child.optFloat("v"))
                    st.x = lx
                    st.y = ly
                    st.timer += lastDt
                    if (st.timer >= st.swellDur) {
                        st.isFall = true
                        st.vy = 18f
                        st.alpha = 1f
                    }
                    val p = min(1f, st.timer / st.swellDur)
                    val sw = (0.35f + 0.65f * p) * baseSc
                    val sh = (0.35f + 0.78f * p) * baseSc
                    scratch.bmpPaint.setAlphaUnit(alpha * (0.28f + 0.68f * p))
                    drawBitmapPart(
                        c,
                        dim,
                        0,
                        0,
                        dim.width,
                        dim.height,
                        st.x - dim.width * sw * 0.5f,
                        st.y,
                        dim.width * sw,
                        dim.height * sh,
                        scratch.bmpPaint,
                        scratch.srcRect,
                        scratch.dstRect,
                    )
                } else {
                    st.vy += gravity * lastDt
                    st.y += st.vy * lastDt
                    if (st.y >= floorY) {
                        ripples.add(
                            OvalRippleItem(st.x, floorY + 8f, 4f, 1.12f, 48f, 38f, 38f * 0.28f, 1.1f, 0.92f * alpha, 0xD8FBFF, 1.7f),
                        )
                        st.isFall = false
                        st.timer = 0f
                        st.swellDur = 1.6f + Random.nextFloat() * 1.5f
                    } else {
                        val sw = baseSc * 0.92f
                        val sh = baseSc * 1.15f
                        scratch.bmpPaint.setAlphaUnit(alpha * st.alpha * 0.94f)
                        drawBitmapPart(
                            c,
                            dim,
                            0,
                            0,
                            dim.width,
                            dim.height,
                            st.x - dim.width * sw * 0.5f,
                            st.y,
                            dim.width * sw,
                            dim.height * sh,
                            scratch.bmpPaint,
                            scratch.srcRect,
                            scratch.dstRect,
                        )
                    }
                }
            }
        }
    }

    private fun renderAttachedNode(
        c: Canvas,
        pack: RigSpritePack,
        node: JSONObject,
        wx: Float,
        wy: Float,
        wAng: Float,
        alpha: Float,
        emergeScale: Float,
    ) {
        when (node.optString("type")) {
            "sprite" -> {
                val bmp = pack.bitmaps[node.optString("sprite")] ?: return
                val scaleEm = if (node.optBoolean("scaleWithEmerge", false)) emergeScale else 1f
                val w = node.optFloat("w") * scaleEm
                val h = node.optFloat("h") * scaleEm
                val ax = node.optFloat("ax", 0.5f)
                val ay = node.optFloat("ay", 0.5f)
                var ang = node.optFloat("rot", 0f) + wAng * node.optFloat("angMul", 0f)
                val spId = node.optString("springId", "")
                if (spId.isNotEmpty()) ang += (springs[spId]?.angle ?: 0f) * node.optFloat("springMul", 1f)
                val subId = node.optString("springSubId", "")
                if (subId.isNotEmpty()) ang -= (springs[subId]?.angle ?: 0f) * node.optFloat("springSubMul", 0f)
                c.save()
                c.translate(wx + node.optFloat("x", 0f), wy + node.optFloat("y", 0f))
                if (ang != 0f) c.rotate(ang * RIG_RAD_TO_DEG)
                scratch.bmpPaint.setAlphaUnit(alpha)
                drawBitmapPart(
                    c,
                    bmp,
                    0,
                    0,
                    bmp.width,
                    bmp.height,
                    -ax * w,
                    -ay * h,
                    w,
                    h,
                    scratch.bmpPaint,
                    scratch.srcRect,
                    scratch.dstRect,
                )
                node.optJSONObject("nectarGlow")?.let { ng ->
                    val fxN = ng.optFloat("fxNectar", 0f)
                    val pulse = 0.80f + 0.20f * sin(simTime * 2.1f + ng.optFloat("phase", 0f))
                    val gs = fxN * pulse * alpha
                    val rad = max(2f, (26f + 14f * fxN) * (0.94f + 0.08f * pulse))
                    drawRadialGlowFx(
                        c,
                        scratch,
                        ng.optFloat("nx"),
                        ng.optFloat("ny"),
                        rad,
                        rad,
                        gs,
                        intArrayOf(0xFFF4AA, 0xFFC642, 0xFFA51E),
                        floatArrayOf(0.70f, 0.36f, 0f),
                        floatArrayOf(0f, 0.42f, 1f),
                        false,
                    )
                }
                c.restore()
            }

            "wave_strip" -> {
                val bmp = pack.bitmaps[node.optString("sprite")] ?: return
                val windShear = lastWindSample * node.optFloat("windShearMul", 0f)
                drawVerticalWaveStrip(
                    c = c,
                    bmp = bmp,
                    scratch = scratch,
                    px = wx + node.optFloat("x", 0f),
                    py = wy + node.optFloat("y", 0f),
                    nw = node.optFloat("w"),
                    nh = node.optFloat("h"),
                    axFrac = node.optFloat("ax", 0.45f),
                    ayFrac = node.optFloat("ay", 0.96f),
                    rot = node.optFloat("rot", 0f),
                    flipX = node.optBoolean("flipX", false),
                    alpha = alpha * node.optFloat("alpha", 0.65f),
                    waveAmp = node.optFloat("waveAmp", 10f),
                    waveFreq = node.optFloat("waveFreq", 4.8f),
                    speed = node.optFloat("speed", 1.4f),
                    phase = node.optFloat("phase", 0f),
                    t = simTime,
                    windShearPx = windShear,
                    slices = node.optInt("slices", 18),
                    driftAmpY = node.optFloat("driftAmpY", 3.8f),
                    breathAmp = node.optFloat("breathAmp", 0.13f),
                )
            }

            "drip_point" -> {
                val style = node.optString("style", "ink")
                if (style == "ink") {
                    val key = node.optString("key")
                    val rec =
                        inkDripTips.getOrPut(key) {
                            InkDripTip(
                                progress = node.optFloat("initProgress", 0.4f),
                                rate = node.optFloat("rate", 0.25f),
                                maxR = node.optFloat("maxR", 3f),
                                floorY = node.optFloat("floorY", 778f),
                                gravity = node.optFloat("gravity", 320f),
                            )
                        }
                    if (alpha > rec.weight) {
                        rec.x = wx
                        rec.y = wy
                        rec.weight = alpha
                    }
                } else if (style == "dew") {
                    val period = node.optFloat("period", 4.5f)
                    val phase = node.optFloat("phase", 0f)
                    val r = node.optFloat("maxR", 3.2f)
                    val floorY = node.optFloat("floorY", 620f)
                    val baseA = alpha * node.optFloat("alpha", 1f)
                    val cyc = ((simTime + phase) % period) / period
                    if (cyc < 0.62f) {
                        val u = cyc / 0.62f
                        val rr = r * (0.25f + 0.85f * u.toDouble().pow(0.7).toFloat())
                        drawDewdropFx(c, scratch, wx, wy + rr * 0.65f * u, rr, 0.88f * u * baseA, 1.25f)
                    } else {
                        val u = (cyc - 0.62f) / 0.38f
                        val fallDist = max(40f, floorY - wy)
                        val y = wy + fallDist * u * u
                        val fade = if (u > 0.86f) (1f - u) / 0.14f else 1f
                        drawDewdropFx(c, scratch, wx, y, r * (0.95f - 0.15f * u), 0.92f * fade * baseA, 1.35f + u * 0.55f)
                        if (u > 0.92f && ripples.size < 12 && Random.nextFloat() < 0.25f) {
                            ripples.add(
                                OvalRippleItem(wx, floorY, 2f, 2f * 0.38f, 16f + r * 2.5f, 36f, 36f * 0.38f, 1.15f, 0.65f, 0xC3E4FF, 1.4f),
                            )
                        }
                    }
                }
            }
        }
    }

    private fun renderInkDripsAndRipples(c: Canvas) {
        val dt = lastDt
        val windOffset = lastWindSample * 260f
        for (tip in inkDripTips.values) {
            val w = tip.weight
            if (w <= 0.05f) continue
            tip.progress += dt * tip.rate
            val vis = min(1f, w)
            if (tip.progress >= 1f) {
                fallingDrops.add(
                    FallingDropItem(tip.x, tip.y + 8.5f, windOffset * 0.25f, 28f, tip.maxR, 0.96f * vis, tip.floorY, tip.gravity),
                )
                tip.progress = 0f
                tip.rate = 0.22f + Random.nextFloat() * 0.14f
            } else {
                val p = tip.progress
                val swell = p.toDouble().pow(0.65).toFloat()
                val stretch = p.toDouble().pow(2.2).toFloat() * 8.5f
                if (p > 0.35f) {
                    scratch.strokePaint.color =
                        AndroidColor.argb(((0.85f * vis * (1f - p * 0.35f)) * 255f).toInt().coerceIn(0, 255), 18, 17, 16)
                    scratch.strokePaint.strokeWidth = max(0.7f, (1f - p) * 2.2f)
                    c.drawLine(tip.x, tip.y - 1f, tip.x, tip.y + stretch, scratch.strokePaint)
                }
                drawInkTeardropFx(c, scratch, tip.x, tip.y + stretch, tip.maxR * 0.85f * swell, tip.maxR * 1.25f * swell, 0.94f * vis)
            }
        }

        for (i in fallingDrops.size - 1 downTo 0) {
            val d = fallingDrops[i]
            d.vy += d.gravity * dt
            d.x += d.vx * dt
            d.y += d.vy * dt
            if (d.y > d.floorY) {
                ripples.add(
                    OvalRippleItem(
                        d.x,
                        d.floorY + 4f + (Random.nextFloat() - 0.5f) * 10f,
                        4f,
                        1.5f,
                        90f,
                        34f,
                        11f,
                        0.45f,
                        0.55f,
                        0x16161A,
                        1.4f,
                    ),
                )
                fallingDrops.removeAt(i)
                continue
            }
            drawInkTeardropFx(c, scratch, d.x, d.y, d.r * 0.85f, d.r * 1.45f, d.alpha)
        }

        for (i in ripples.size - 1 downTo 0) {
            val r = ripples[i]
            r.rx += r.growRx * dt
            r.ry += r.growRy * dt
            r.alpha -= r.fadeRate * dt
            if (r.alpha <= 0.01f || r.rx > r.maxRx) {
                ripples.removeAt(i)
                continue
            }
            scratch.strokePaint.color =
                AndroidColor.argb(
                    (r.alpha * 255f).toInt().coerceIn(0, 255),
                    AndroidColor.red(r.rgb),
                    AndroidColor.green(r.rgb),
                    AndroidColor.blue(r.rgb),
                )
            scratch.strokePaint.strokeWidth = r.strokeW
            scratch.dstRect.set(r.x - r.rx, r.y - r.ry, r.x + r.rx, r.y + r.ry)
            c.drawOval(scratch.dstRect, scratch.strokePaint)
        }
    }

    private fun renderParticleSystems(
        c: Canvas,
        stageFloat: Float,
        fxMix: Float,
        plantHMix: Float,
    ) {
        val t = simTime
        val dt = lastDt
        scene.particleConfigs.forEachIndexed { idx, cfg ->
            when (cfg.optString("kind")) {
                "gold_motes" -> {
                    val goldAlpha = cfg.optFloat("alphaMul", 0.48f) * fxMix
                    if (goldAlpha <= 0.02f) return@forEachIndexed
                    val pool = particlePools[idx] ?: return@forEachIndexed
                    val rgb = cfg.optInt("rgb", 0xE0BE6E)
                    val windDx = lastWindSample * cfg.optFloat("windOffsetMul", 65f)
                    scratch.fxPaint.shader = null
                    for (m in pool) {
                        val py = m.y - ((t * 10f * m.speed + m.phase * 40f) % 180f) + 90f
                        val px = m.x + sin(t * 0.8f + m.phase) * 14f + windDx
                        val tw = 0.45f + 0.55f * sin(t * 2.2f + m.phase * 2f)
                        scratch.fxPaint.color =
                            AndroidColor.argb(
                                ((goldAlpha * tw) * 255f).toInt().coerceIn(0, 255),
                                AndroidColor.red(rgb),
                                AndroidColor.green(rgb),
                                AndroidColor.blue(rgb),
                            )
                        c.drawCircle(px, py, m.r, scratch.fxPaint)
                    }
                }
                "ember_trails" -> {
                    for (e in emberTrails) {
                        val p = (e.life / e.maxLife).coerceIn(0f, 1f)
                        val a = sin(p * PI.toFloat()) * 0.92f
                        if (a <= 0.02f) continue
                        val dx = e.x - e.px
                        val dy = e.y - e.py
                        scratch.addStrokePaint.color = AndroidColor.argb((a * 0.50f * 255f).toInt().coerceIn(0, 255), 255, 145, 35)
                        scratch.addStrokePaint.strokeWidth = max(1f, e.r * 0.82f)
                        c.drawLine(e.x, e.y, e.x - dx * 3.6f, e.y - dy * 3.6f, scratch.addStrokePaint)
                        scratch.addPaint.shader = null
                        scratch.addPaint.color = AndroidColor.argb((a * 255f).toInt().coerceIn(0, 255), 255, 224, 130)
                        c.drawCircle(e.x, e.y, e.r * 1.4f, scratch.addPaint)
                    }
                }
                "drifting_motes" -> {
                    val weight = ((stageFloat - cfg.optFloat("stageStart", 7.5f)) / cfg.optFloat("stageSpan", 3f)).coerceIn(0f, 1f)
                    if (weight <= 0.02f) return@forEachIndexed
                    val pool = particlePools[idx] ?: return@forEachIndexed
                    scratch.addPaint.shader = null
                    for (m in pool) {
                        val p = (m.life / m.maxLife).coerceIn(0f, 1f)
                        val tw = 0.65f + 0.35f * sin(t * 1.4f + m.phase)
                        val a = sin(p * PI.toFloat()) * tw * 0.80f * weight
                        if (a <= 0.02f) continue
                        scratch.addPaint.color = AndroidColor.argb((a * 255f).toInt().coerceIn(0, 255), 255, 232, 145)
                        c.drawCircle(m.x, m.y, m.r * 1.4f, scratch.addPaint)
                    }
                }
                "rising_glow_embers" -> {
                    val pool = particlePools[idx] ?: return@forEachIndexed
                    val cx = cfg.optFloat("cx", 450f)
                    val gy = cfg.optFloat("groundY", 812f)
                    for (e in pool) {
                        e.y -= (e.vy * dt) / max(360f, plantHMix + 140f)
                        if (e.y < 0f) {
                            e.y = 1f
                            e.x = (Random.nextFloat() - 0.5f) * (240f + 200f * fxMix)
                        }
                        if (e.tier > min(1f, fxMix * 1.05f)) continue
                        val fade = sin(e.y * PI.toFloat())
                        val tw = 0.6f + 0.4f * sin(t * 4.5f + e.phase)
                        val a = min(0.90f, fade * tw * min(1f, fxMix * 1.1f))
                        if (a <= 0.02f) continue
                        val ex = cx + e.x + sin(t * 1.8f + e.phase) * 14f
                        val ey = gy - 35f - (1f - e.y) * (plantHMix * 1.05f + 40f)
                        val rad = e.r * (0.75f + 0.35f * tw) * 3f
                        drawRadialGlowFx(
                            c,
                            scratch,
                            ex,
                            ey,
                            rad,
                            rad,
                            a,
                            intArrayOf(0xFFF0AF, 0xFF9134, 0xFF5A14),
                            floatArrayOf(1f, 0.65f, 0f),
                            floatArrayOf(0f, 0.45f, 1f),
                            false,
                        )
                    }
                }
                "floating_star_motes" -> {
                    if (fxMix <= 0.04f) return@forEachIndexed
                    val pool = particlePools[idx] ?: return@forEachIndexed
                    val w = cfg.optFloat("canvasW", 900f)
                    val maxTreeH = w * 0.84f
                    val groundY = w * 0.91f
                    val activeCount = min(pool.size, (pool.size * fxMix).roundToInt())
                    for (i in 0 until activeCount) {
                        val m = pool[i]
                        val mx = w * 0.5f + m.x * maxTreeH * 0.78f + sin(t * 0.9f + m.phase) * 14f
                        val my = groundY - m.y * maxTreeH * 0.92f
                        val fade = sin(m.y * PI.toFloat())
                        val tw = 0.55f + 0.45f * sin(t * 3.1f + m.phase)
                        val a = fade * tw * 0.76f * fxMix
                        if (a <= 0.02f) continue
                        val r = max(2f, m.r * (0.8f + 0.35f * tw) * 2.6f)
                        val rgbs = if (m.flag) intArrayOf(0xFFF8CE, 0xF4D176, 0xF4D176) else intArrayOf(0xDAE4FF, 0x94A4F2, 0x94A4F2)
                        val alphas = if (m.flag) floatArrayOf(1f, 0.45f, 0f) else floatArrayOf(0.9f, 0.35f, 0f)
                        drawRadialGlowFx(c, scratch, mx, my, r, r, a, rgbs, alphas, floatArrayOf(0f, 0.48f, 1f), false)
                    }
                }
                "floating_nectar_motes" -> {
                    if (fxMix <= 0.01f) return@forEachIndexed
                    val pool = particlePools[idx] ?: return@forEachIndexed
                    val cx = cfg.optFloat("cx", 450f)
                    val gy = cfg.optFloat("groundY", 760f)
                    val theta = springs[cfg.optString("springId")]?.angle ?: 0f
                    val activeCount = min(pool.size, (4f + 24f * fxMix).roundToInt())
                    for (i in 0 until activeCount) {
                        val m = pool[i]
                        m.life += dt * (0.14f + (i % 5) * 0.025f)
                        if (m.life >= 1f) {
                            m.life = 0f
                            m.x = (Random.nextFloat() - 0.5f) * 480f
                            m.y = 60f + Random.nextFloat() * 260f
                        }
                        val px = cx + m.x + sin(t * 1.1f + m.phase) * 18f + theta * 110f
                        val py = gy - 120f - m.y - m.life * 155f
                        val fade = sin(m.life * PI.toFloat()) * (0.65f + 0.35f * sin(t * 3.4f + m.phase)) * min(1f, fxMix)
                        if (fade < 0.02f) continue
                        val rad = max(2f, m.r * 4.2f)
                        drawRadialGlowFx(
                            c,
                            scratch,
                            px,
                            py,
                            rad,
                            rad,
                            fade,
                            intArrayOf(0xFFF6B9, 0xFFCE4B, 0xFFB428),
                            floatArrayOf(0.92f, 0.44f, 0f),
                            floatArrayOf(0f, 0.35f, 1f),
                            false,
                        )
                    }
                }
                "drifting_spores" -> {
                    if (fxMix <= 0.01f) return@forEachIndexed
                    val pool = particlePools[idx] ?: return@forEachIndexed
                    val theta = springs[cfg.optString("springId")]?.angle ?: 0f
                    val minY = max(30f, 520f - plantHMix)
                    val activeCount = max(5, (pool.size * min(1f, fxMix)).roundToInt())
                    for (i in 0 until activeCount) {
                        val p = pool[i]
                        p.x += (p.vx + sin(t * 0.9f + p.phase) * 10f + theta * 90f) * dt
                        p.y += p.vy * dt
                        p.life += dt * 0.22f
                        if (p.y < minY || p.life > 1f) {
                            p.x = 220f + Random.nextFloat() * 360f
                            p.y = 530f - Random.nextFloat() * min(280f, plantHMix * 0.75f)
                            p.life = 0f
                        }
                        val a = sin(p.life * PI.toFloat()) * min(1f, fxMix) * 0.82f
                        if (a <= 0.02f) continue
                        val rad = max(2f, p.r * 3f)
                        val rgbs = if (p.flag) intArrayOf(0xF2F8FF, 0xB2CEFF, 0xB2CEFF) else intArrayOf(0xFFFCE0, 0xF8E098, 0xF8E098)
                        val alphas = if (p.flag) floatArrayOf(1f, 0.52f, 0f) else floatArrayOf(1f, 0.48f, 0f)
                        drawRadialGlowFx(c, scratch, p.x, p.y, rad, rad, a, rgbs, alphas, floatArrayOf(0f, 0.45f, 1f), false)
                    }
                }
                "rising_dual_motes" -> {
                    if (fxMix <= 0.05f) return@forEachIndexed
                    val total = cfg.optInt("count", 34)
                    val activeCount = floor(total * min(1f, fxMix)).toInt()
                    val moundCx = cfg.optFloat("moundCx", 450f)
                    val moundBottomY = cfg.optFloat("moundBottomY", 835f)
                    val accentEvery = cfg.optInt("accentEvery", 5).coerceAtLeast(1)
                    val pCore = rgbFromJson(cfg.optJSONArray("primaryRgb"), 190, 252, 255)
                    val pOut = rgbFromJson(cfg.optJSONArray("primaryOuterRgb"), 95, 228, 255)
                    val aCore = rgbFromJson(cfg.optJSONArray("accentRgb"), 255, 244, 185)
                    val aOut = rgbFromJson(cfg.optJSONArray("accentOuterRgb"), 250, 210, 120)
                    val spread = 120f + fxMix * 185f
                    for (i in 0 until activeCount) {
                        val seed = i * 1.73f + 0.41f
                        val xOff = (sin(i * 12.9898f) * 43758.5453f) % 1f
                        val speed = 0.14f + (i % 7) * 0.032f
                        val size = 2.0f + (i % 4) * 1.15f
                        val phase = (i.toFloat() / total) * (2f * PI.toFloat())
                        val rawLife = (t * speed + phase) % 1f
                        val life = if (rawLife < 0f) rawLife + 1f else rawLife
                        val fade = sin(life * PI.toFloat())
                        val mx = moundCx + (xOff - 0.5f) * 2f * spread + sin(t * 1.4f + seed) * 18f
                        val my = moundBottomY - 125f - life * (190f + fxMix * 490f)
                        val r = size * (0.7f + 0.45f * fade)
                        val a = fade * 0.72f * fxMix
                        if (a <= 0.015f) continue
                        val isAccent = i % accentEvery == 0
                        val rgbs = if (isAccent) intArrayOf(aCore, aOut, aOut) else intArrayOf(pCore, pOut, pOut)
                        val alphas = if (isAccent) floatArrayOf(1f, 0.35f, 0f) else floatArrayOf(1f, 0.38f, 0f)
                        drawRadialGlowFx(c, scratch, mx, my, r * 3f, r * 3f, a, rgbs, alphas, floatArrayOf(0f, 0.5f, 1f), false)
                    }
                }
            }
        }
    }
}

private fun JSONObject.optIntArray(key: String): IntArray {
    val arr = optJSONArray(key) ?: return IntArray(0)
    return IntArray(arr.length()) { i -> arr.optInt(i) }
}

private fun JSONObject.optFloatArray(key: String): FloatArray {
    val arr = optJSONArray(key) ?: return FloatArray(0)
    return FloatArray(arr.length()) { i -> arr.optDouble(i, 0.0).toFloat() }
}

private fun parseGenericRigScene(raw: String): GenericRigScene? =
    runCatching {
        val root = JSONObject(raw)
        val wObj = root.optJSONObject("wind") ?: JSONObject()
        val harmonics = ArrayList<WindHarmonic>()
        wObj.optJSONArray("harmonics")?.forEachObject { _, h ->
            harmonics.add(
                WindHarmonic(
                    amp = h.optFloat("amp"),
                    freq = h.optFloat("freq"),
                    phase = h.optFloat("phase"),
                    useCos = h.optBoolean("useCos", false),
                ),
            )
        }
        val wind =
            WindProfile(
                scaleMul = wObj.optFloat("scaleMul", 1f),
                clampMax = wObj.optFloat("clampMax", 2.5f),
                bias = wObj.optFloat("bias", 0f),
                zeroThreshold = wObj.optFloat("zeroThreshold", 0.001f),
                harmonics = harmonics,
            )
        val gObj = root.optJSONObject("glow")
        val glow =
            GlowProfile(
                durationSec = gObj?.optFloat("durationSec", 3.0f) ?: 3.0f,
                gapSec = gObj?.optFloat("gapSec", 2.0f) ?: 2.0f,
                strength = gObj?.optFloat("strength", 0.52f) ?: 0.52f,
            )
        val springDefs = ArrayList<SpringDef>()
        val activeStageMap = HashMap<String, Int>()
        root.optJSONArray("springs")?.forEachObject { _, s ->
            val id = s.getString("id")
            if (s.has("activeStageIdx") && !s.isNull("activeStageIdx")) {
                activeStageMap[id] = s.getInt("activeStageIdx")
            }
            springDefs.add(
                SpringDef(
                    id = id,
                    k = s.optFloat("k", 18f),
                    d = s.optFloat("d", 3.5f),
                    clampMin = s.optFloat("clampMin", -0.25f),
                    clampMax = s.optFloat("clampMax", 0.25f),
                    windMul = s.optFloat("windMul", 1f),
                    windTimeLag = s.optFloat("windTimeLag", 0f),
                    windPhaseShift = s.optFloat("windPhaseShift", 0f),
                    useStageSway = s.optBoolean("useStageSway", false),
                    stageSwayPow = if (s.optBoolean("useStageFlutter", false)) 2f else 1f,
                    oscAmp = s.optFloat("oscAmp", 0f),
                    oscFreq = s.optFloat("oscFreq", 0f),
                    oscPhase = s.optFloat("oscPhase", 0f),
                    oscWindBase = s.optFloat("oscWindBase", 1f),
                    oscWindMul = s.optFloat("oscWindMul", 0f),
                    oscWindCap = s.optFloat("oscWindCap", 10f),
                    osc2Amp = s.optFloat("osc2Amp", 0f),
                    osc2Freq = s.optFloat("osc2Freq", 0f),
                    osc2Phase = s.optFloat("osc2Phase", 0f),
                    parentId = s.optString("parentId", "").takeIf { it.isNotEmpty() },
                    parentAccGain = s.optFloat("parentAccGain", 0f),
                    parentVelGain = s.optFloat("parentVelGain", 0f),
                    targetClamp = s.optFloat("targetClamp", 10f),
                ),
            )
        }
        val particles = ArrayList<JSONObject>()
        root.optJSONArray("particleSystems")?.forEachObject { _, p -> particles.add(p) }
        val stages = ArrayList<GenericStage>()
        root.getJSONArray("stages").forEachObject { _, st ->
            val nodes = ArrayList<JSONObject>()
            st.optJSONArray("nodes")?.forEachObject { _, n -> nodes.add(n) }
            stages.add(
                GenericStage(
                    id = st.getInt("id"),
                    baseKey = st.optString("baseKey", "stage_${st.getInt("id")}"),
                    swayAmp = st.optFloat("swayAmp", 1f),
                    flutterAmp = st.optFloat("flutterAmp", 0.04f),
                    fxScale = st.optFloat("fxScale", 1f),
                    plantH = st.optFloat("plantH", 400f),
                    emergeBase = st.optFloat("emergeBase", 1f),
                    nodes = nodes,
                ),
            )
        }
        GenericRigScene(
            canvasSize = root.optFloat("canvasSize", 900f),
            timeScale = root.optFloat("timeScale", 0.5f),
            maxStepDt = root.optFloat("maxStepDt", 0.045f),
            stageCrossfade = root.optString("stageCrossfade", "smoothstep"),
            wind = wind,
            glow = glow,
            springDefs = springDefs,
            springActiveStage = activeStageMap,
            particleConfigs = particles,
            stages = stages,
        )
    }.getOrNull()

/**
 * 100% generic, plant-agnostic Type 2 modular sprite-rig renderer.
 * Every Type 2 plant is loaded purely from `plant_rigs/<assetDir>/rig_scene.json` + its WebP sprites
 * with zero per-species code or branches.
 */
@Composable
internal fun ModularSpriteRigCanvas(
    assetDir: String,
    stageProgress: Float,
    windScale: Float,
    @Suppress("UNUSED_PARAMETER") interactive: Boolean,
    modifier: Modifier,
    placeholder: @Composable () -> Unit = { Box(modifier) },
) {
    val pack = rememberRigSpritePack(assetDir, listOf("rig_scene.json"))
    val runtime =
        remember(pack) {
            pack
                ?.jsonFiles
                ?.get("rig_scene.json")
                ?.let(::parseGenericRigScene)
                ?.let { scene ->
                    GenericRigRuntime(scene).apply {
                        step(0f, windScale, stageProgress)
                    }
                }
        }
    if (pack == null || runtime == null) {
        placeholder()
        return
    }

    var frameNanos by remember(runtime) { mutableLongStateOf(0L) }
    var lastNanos by remember(runtime) { mutableLongStateOf(0L) }

    LaunchedEffect(runtime) {
        while (true) {
            withFrameNanos { now ->
                val rawDt =
                    if (lastNanos == 0L) {
                        0.016f
                    } else {
                        ((now - lastNanos) / 1_000_000_000f).coerceIn(0.001f, runtime.scene.maxStepDt)
                    }
                lastNanos = now
                runtime.step(rawDt * runtime.scene.timeScale, windScale, stageProgress)
                frameNanos = now
            }
        }
    }

    val canvasDim = runtime.scene.canvasSize

    Canvas(modifier = modifier.fillMaxSize()) {
        val tickRead = frameNanos
        if (tickRead < 0L) return@Canvas
        val scale = min(size.width, size.height) / canvasDim
        val ox = (size.width - canvasDim * scale) * 0.5f
        val oy = (size.height - canvasDim * scale) * 0.5f
        drawIntoCanvas { composeCanvas ->
            val c = composeCanvas.nativeCanvas
            c.save()
            c.translate(ox, oy)
            c.scale(scale, scale)
            runtime.render(c, pack, stageProgress)
            c.restore()
        }
    }
}
