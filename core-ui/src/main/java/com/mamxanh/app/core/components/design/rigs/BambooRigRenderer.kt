package com.mamxanh.app.core.components.design.rigs

import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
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
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sin
import kotlin.random.Random
import android.graphics.Color as AndroidColor

private const val BAMBOO_CANVAS = 900f
private const val BEND_SLICES = 14
private const val RAD_TO_DEG = (180.0 / PI).toFloat()
private const val BAMBOO_TIME_SCALE = 0.5f

private data class BambooAnchor(
    val ax: Float,
    val ay: Float,
)

private data class BambooPartPhys(
    val k: Float,
    val c: Float,
    val windMul: Float,
    val phase: Float,
    val rootFrac: Float = 0f,
    val crownFrac: Float = 0f,
    val isPendulum: Boolean = false,
)

private data class BambooSpring(
    var ang: Float = 0f,
    var vel: Float = 0f,
)

private data class BambooBaseSpec(
    val sprite: String,
    val lip: String,
    val cx: Float,
    val by: Float,
    val w: Float,
)

private data class BambooChildSpec(
    val id: String,
    val sprite: String,
    val ox: Float,
    val oy: Float,
    val h: Float,
    val rot: Float,
)

private data class BambooTipSpec(
    val ox: Float,
    val oy: Float,
)

private data class BambooPartSpec(
    val id: String,
    val sprite: String,
    val layer: String,
    val px: Float,
    val py: Float,
    val h: Float,
    val rot: Float,
    val children: List<BambooChildSpec>,
    val smokeTips: List<BambooTipSpec>,
    val dripTips: List<BambooTipSpec>,
)

private data class BambooSmokeSpec(
    val type: String,
    val sprite: String,
    val partId: String,
    val tipIdx: Int,
    val px: Float,
    val py: Float,
    val dx: Float,
    val dy: Float,
    val h: Float,
    val ax: Float,
    val ay: Float,
    val rot: Float,
    val flipX: Boolean,
    val alpha: Float,
)

private data class BambooStageSpec(
    val fxScale: Float,
    val base: BambooBaseSpec,
    val parts: List<BambooPartSpec>,
    val smokeBack: List<BambooSmokeSpec>,
    val smokeFront: List<BambooSmokeSpec>,
)

private data class DripTipState(
    val key: String,
    var x: Float = 450f,
    var y: Float = 300f,
    var progress: Float = 0f,
    var rate: Float = 0.25f,
    val maxR: Float = 3f,
    var weight: Float = 0f,
)

private data class FallingDrop(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val r: Float,
    val alpha: Float,
)

private data class InkRipple(
    val x: Float,
    val y: Float,
    var rx: Float,
    var ry: Float,
    var alpha: Float,
)

private data class GoldMote(
    val x: Float,
    val y: Float,
    val r: Float,
    val phase: Float,
    val speed: Float,
)

private data class BendSeg(
    val sx: Float,
    val sy: Float,
    val ang: Float,
    val yBot: Float,
    val yTop: Float,
)

private data class BendSpine(
    val yRootTop: Float,
    val yCrownBot: Float,
    val sliceH: Float,
    val segs: List<BendSeg>,
    val crownX: Float,
    val crownY: Float,
)

private val BAMBOO_PART_PHYS: Map<String, BambooPartPhys> =
    mapOf(
        "s1_shoot" to BambooPartPhys(36f, 5.4f, 0.32f, 0.0f, 0.14f, 0.80f),
        "m2_shoot" to BambooPartPhys(30f, 4.6f, 0.48f, 0.3f, 0.12f, 0.78f),
        "m3_single" to BambooPartPhys(22f, 3.6f, 0.78f, 0.6f, 0.10f, 0.74f),
        "m4_twin" to BambooPartPhys(19f, 3.3f, 0.86f, 0.9f, 0.10f, 0.72f),
        "m5_twin_third" to BambooPartPhys(18f, 3.1f, 0.90f, 1.2f, 0.10f, 0.72f),
        "m6_early_tri" to BambooPartPhys(17f, 3.0f, 0.92f, 0.4f, 0.10f, 0.72f),
        "s2_left" to BambooPartPhys(18f, 3.0f, 1.05f, 0.7f, 0.10f, 0.72f),
        "s2_center" to BambooPartPhys(15f, 2.8f, 0.95f, 0.0f, 0.10f, 0.72f),
        "s2_right" to BambooPartPhys(20f, 3.2f, 1.10f, 1.5f, 0.10f, 0.72f),
        "m8_awakening" to BambooPartPhys(16f, 2.9f, 0.86f, 0.5f, 0.10f, 0.70f),
        "m9_canopy" to BambooPartPhys(15f, 2.8f, 0.84f, 0.8f, 0.10f, 0.70f),
        "m10_grove" to BambooPartPhys(14f, 2.7f, 0.84f, 0.2f, 0.10f, 0.70f),
        "m11_ink_drenched" to BambooPartPhys(14f, 2.7f, 0.82f, 0.4f, 0.10f, 0.70f),
        "s3_bg" to BambooPartPhys(13f, 2.7f, 0.74f, 1.1f, 0.10f, 0.72f),
        "s3_left" to BambooPartPhys(16f, 2.8f, 1.15f, 0.5f, 0.10f, 0.72f),
        "s3_main" to BambooPartPhys(14f, 2.6f, 0.85f, 0.0f, 0.09f, 0.72f),
        "s3_right" to BambooPartPhys(17f, 2.9f, 1.05f, 1.8f, 0.10f, 0.72f),
        "tassel_l" to BambooPartPhys(22f, 2.2f, 1.90f, 0.9f, isPendulum = true),
        "tassel_r" to BambooPartPhys(24f, 2.3f, 1.85f, 1.6f, isPendulum = true),
        "tassel_ul" to BambooPartPhys(26f, 2.4f, 1.75f, 2.3f, isPendulum = true),
    )

private class BambooSimulation(
    val anchors: Map<String, BambooAnchor>,
    val stages: List<BambooStageSpec>,
) {
    val springs = BAMBOO_PART_PHYS.keys.associateWith { BambooSpring() }
    val liveDripMap = LinkedHashMap<String, DripTipState>()
    val liveDripTips: List<DripTipState>
    val fallingDrops = ArrayList<FallingDrop>()
    val inkRipples = ArrayList<InkRipple>()
    val goldMotes =
        List(24) { i ->
            val rng = Random(1001 + i)
            GoldMote(
                x = 210f + rng.nextFloat() * 480f,
                y = 150f + rng.nextFloat() * 550f,
                r = 1.1f + rng.nextFloat() * 2.0f,
                phase = rng.nextFloat() * (2f * PI.toFloat()),
                speed = 0.22f + rng.nextFloat() * 0.40f,
            )
        }
    val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    val fxPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    val srcRect = Rect()
    val dstRect = RectF()
    val dropPath = Path()
    var simTime = 0f
    var lastStepDt = 0.008f

    init {
        var seq = 0
        for (st in stages) {
            for (p in st.parts) {
                p.dripTips.forEachIndexed { ti, _ ->
                    val key = "${p.id}_$ti"
                    if (!liveDripMap.containsKey(key)) {
                        liveDripMap[key] =
                            DripTipState(
                                key = key,
                                progress = (seq * 0.29f + 0.42f) % 1.0f,
                                rate = 0.25f + (seq % 3) * 0.07f,
                                maxR = if (ti == 0) 3.4f else 2.7f,
                            )
                        seq++
                    }
                }
            }
        }
        liveDripTips = liveDripMap.values.toList()
    }

    fun sampleWind(
        t: Float,
        phase: Float,
        windStrength: Float,
    ): Float {
        if (windStrength <= 0.001f) return 0f
        val base = sin(t * 1.55f + phase) * 0.042f + sin(t * 3.1f + phase * 1.7f) * 0.018f + 0.014f
        return base * windStrength
    }

    fun applyPoke(
        cx: Float,
        cy: Float,
        vxHint: Float,
    ) {
        val dir =
            if (vxHint != 0f) {
                sign(vxHint)
            } else if (cx < 450f) {
                1f
            } else {
                -1f
            }
        val mag = if (vxHint != 0f) min(2.6f, abs(vxHint) * 0.08f + 0.5f) else 1.45f
        for ((id, st) in springs) {
            val cfg = BAMBOO_PART_PHYS[id] ?: continue
            val jitter = 0.75f + Random.nextFloat() * 0.5f
            st.vel += dir * mag * (if (cfg.isPendulum) 1.8f else 0.72f) * jitter
        }
        var best: DripTipState? = null
        var bestDist = Float.POSITIVE_INFINITY
        for (tip in liveDripTips) {
            if (tip.weight < 0.25f) continue
            val d = hypot(tip.x - cx, tip.y - cy)
            if (d < bestDist) {
                bestDist = d
                best = tip
            }
        }
        if (best != null && best.progress > 0.25f) {
            fallingDrops.add(
                FallingDrop(
                    x = best.x,
                    y = best.y + best.progress * 7f,
                    vx = dir * 18f,
                    vy = 35f,
                    r = best.maxR * (0.65f + 0.35f * best.progress),
                    alpha = 0.94f * min(1f, best.weight),
                ),
            )
            best.progress = 0f
        }
    }

    fun step(
        dt: Float,
        windScale: Float,
    ): Float {
        lastStepDt = dt
        simTime += dt
        val windStrength = (windScale * 0.45f).coerceIn(0f, 1.25f)
        val windOffset = sampleWind(simTime, 0f, windStrength) * 260f
        for ((id, st) in springs) {
            val cfg = BAMBOO_PART_PHYS[id] ?: continue
            val targetAng = sampleWind(simTime, cfg.phase, windStrength) * cfg.windMul
            val force = (targetAng - st.ang) * cfg.k - st.vel * cfg.c
            st.vel += force * dt
            st.ang = (st.ang + st.vel * dt).coerceIn(-0.34f, 0.34f)
        }
        for (tip in liveDripTips) tip.weight = 0f
        return windOffset
    }

    fun buildBendSpine(
        ayPx: Float,
        rootFrac: Float,
        crownFrac: Float,
        swayAng: Float,
    ): BendSpine {
        val yRootTop = -ayPx * rootFrac
        val yCrownBot = -ayPx * crownFrac
        val span = yRootTop - yCrownBot
        val sliceH = span / BEND_SLICES
        val segs = ArrayList<BendSeg>(BEND_SLICES)
        var sx = 0f
        var sy = yRootTop
        for (k in 0 until BEND_SLICES) {
            val uMid = (k + 0.5f) / BEND_SLICES
            val smooth = uMid * uMid * (3f - 2f * uMid)
            val ang = swayAng * smooth
            val yBot = yRootTop - k * sliceH
            val yTop = yBot - sliceH
            segs.add(BendSeg(sx, sy, ang, yBot, yTop))
            sx += sin(ang) * sliceH
            sy -= cos(ang) * sliceH
        }
        return BendSpine(yRootTop, yCrownBot, sliceH, segs, sx, sy)
    }

    fun localToWorld(
        p: BambooPartSpec,
        nw: Float,
        nh: Float,
        cfg: BambooPartPhys?,
        swayAng: Float,
        ox: Float,
        oy: Float,
    ): Pair<Float, Float> {
        val anc = anchors[p.sprite] ?: BambooAnchor(0.5f, 0.97f)
        val ayPx = anc.ay * nh
        val lx = ox * nw
        val ly = oy * nh
        var dx = lx
        var dy = ly
        if (cfg != null && cfg.rootFrac > 0f && abs(swayAng) > 1e-6f) {
            val spine = buildBendSpine(ayPx, cfg.rootFrac, cfg.crownFrac, swayAng)
            if (ly >= spine.yRootTop) {
                dx = lx
                dy = ly
            } else if (ly <= spine.yCrownBot) {
                val relY = ly - spine.yCrownBot
                val c = cos(swayAng)
                val s = sin(swayAng)
                dx = spine.crownX + lx * c - relY * s
                dy = spine.crownY + lx * s + relY * c
            } else {
                val k = floor((spine.yRootTop - ly) / spine.sliceH).toInt().coerceIn(0, BEND_SLICES - 1)
                val seg = spine.segs[k]
                val relY = ly - seg.yBot
                val c = cos(seg.ang)
                val s = sin(seg.ang)
                dx = seg.sx + lx * c - relY * s
                dy = seg.sy + lx * s + relY * c
            }
        } else if (cfg == null || cfg.rootFrac <= 0f) {
            val c = cos(swayAng)
            val s = sin(swayAng)
            dx = lx * c - ly * s
            dy = lx * s + ly * c
        }
        val cr = cos(p.rot)
        val sr = sin(p.rot)
        return (p.px + dx * cr - dy * sr) to (p.py + dx * sr + dy * cr)
    }
}

private fun parseBambooSimulation(pack: RigSpritePack): BambooSimulation? =
    runCatching {
        val anchorsJson = JSONObject(pack.jsonFiles.getValue("anchors.json"))
        val anchors = HashMap<String, BambooAnchor>()
        anchorsJson.keys().forEach { k ->
            val obj = anchorsJson.getJSONObject(k)
            anchors[k] = BambooAnchor(obj.optFloat("ax", 0.5f), obj.optFloat("ay", 0.97f))
        }
        val rigJson = JSONObject(pack.jsonFiles.getValue("rig_spec.json"))
        val stagesArr = rigJson.getJSONArray("stages")
        val stages = ArrayList<BambooStageSpec>(stagesArr.length())
        stagesArr.forEachObject { _, stObj ->
            val bObj = stObj.getJSONObject("base")
            val base =
                BambooBaseSpec(
                    sprite = bObj.getString("sprite"),
                    lip = bObj.optString("lip", ""),
                    cx = bObj.optFloat("cx", 450f),
                    by = bObj.optFloat("by", 815f),
                    w = bObj.optFloat("w", 400f),
                )
            val parts = ArrayList<BambooPartSpec>()
            stObj.optJSONArray("parts")?.forEachObject { _, pObj ->
                val children = ArrayList<BambooChildSpec>()
                pObj.optJSONArray("children")?.forEachObject { _, cObj ->
                    children.add(
                        BambooChildSpec(
                            id = cObj.getString("id"),
                            sprite = cObj.getString("sprite"),
                            ox = cObj.optFloat("ox"),
                            oy = cObj.optFloat("oy"),
                            h = cObj.optFloat("h"),
                            rot = cObj.optFloat("rot"),
                        ),
                    )
                }
                val smokeTips = ArrayList<BambooTipSpec>()
                pObj.optJSONArray("smokeTips")?.forEachObject { _, tObj ->
                    smokeTips.add(BambooTipSpec(tObj.optFloat("ox"), tObj.optFloat("oy")))
                }
                val dripTips = ArrayList<BambooTipSpec>()
                pObj.optJSONArray("dripTips")?.forEachObject { _, tObj ->
                    dripTips.add(BambooTipSpec(tObj.optFloat("ox"), tObj.optFloat("oy")))
                }
                parts.add(
                    BambooPartSpec(
                        id = pObj.getString("id"),
                        sprite = pObj.getString("sprite"),
                        layer = pObj.optString("layer", "mid"),
                        px = pObj.optFloat("px"),
                        py = pObj.optFloat("py"),
                        h = pObj.optFloat("h"),
                        rot = pObj.optFloat("rot"),
                        children = children,
                        smokeTips = smokeTips,
                        dripTips = dripTips,
                    ),
                )
            }

            fun parseSmoke(key: String): List<BambooSmokeSpec> {
                val list = ArrayList<BambooSmokeSpec>()
                stObj.optJSONArray(key)?.forEachObject { _, sObj ->
                    list.add(
                        BambooSmokeSpec(
                            type = sObj.optString("type", "static"),
                            sprite = sObj.optString("sprite", "smoke_brush"),
                            partId = sObj.optString("partId", ""),
                            tipIdx = sObj.optInt("tipIdx", 0),
                            px = sObj.optFloat("px"),
                            py = sObj.optFloat("py"),
                            dx = sObj.optFloat("dx"),
                            dy = sObj.optFloat("dy"),
                            h = sObj.optFloat("h", 120f),
                            ax = sObj.optFloat("ax", 0.5f),
                            ay = sObj.optFloat("ay", 0.5f),
                            rot = sObj.optFloat("rot"),
                            flipX = sObj.optBoolean("flipX", false),
                            alpha = sObj.optFloat("alpha", 0.65f),
                        ),
                    )
                }
                return list
            }
            stages.add(
                BambooStageSpec(
                    fxScale = stObj.optFloat("fxScale", 0.5f),
                    base = base,
                    parts = parts,
                    smokeBack = parseSmoke("smokeBack"),
                    smokeFront = parseSmoke("smokeFront"),
                ),
            )
        }
        BambooSimulation(anchors, stages)
    }.getOrNull()

@Composable
internal fun BambooRigCanvas(
    stageProgress: Float,
    windScale: Float,
    interactive: Boolean,
    modifier: Modifier,
) {
    val pack = rememberRigSpritePack("bamboo", listOf("anchors.json", "rig_spec.json"))
    val sim = remember(pack) { pack?.let(::parseBambooSimulation) }
    if (pack == null || sim == null) {
        Box(modifier)
        return
    }

    var frameNanos by remember { mutableLongStateOf(0L) }
    var lastNanos by remember { mutableLongStateOf(0L) }
    var latestWindOffset by remember { mutableLongStateOf(0L) }

    LaunchedEffect(sim) {
        while (true) {
            withFrameNanos { now ->
                val rawDt =
                    if (lastNanos == 0L) {
                        0.016f
                    } else {
                        ((now - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                    }
                val dt = rawDt * BAMBOO_TIME_SCALE
                lastNanos = now
                latestWindOffset = sim.step(dt, windScale).toRawBits().toLong()
                frameNanos = now
            }
        }
    }

    val gestureMod =
        if (interactive) {
            Modifier
                .pointerInput(sim) {
                    detectTapGestures { off ->
                        val scale = min(size.width, size.height) / BAMBOO_CANVAS
                        val ox = (size.width - BAMBOO_CANVAS * scale) * 0.5f
                        val oy = (size.height - BAMBOO_CANVAS * scale) * 0.5f
                        sim.applyPoke((off.x - ox) / scale, (off.y - oy) / scale, 0f)
                    }
                }.pointerInput(sim) {
                    detectDragGestures { change, dragAmount ->
                        if (abs(dragAmount.x) > 4f) {
                            val scale = min(size.width, size.height) / BAMBOO_CANVAS
                            val ox = (size.width - BAMBOO_CANVAS * scale) * 0.5f
                            val oy = (size.height - BAMBOO_CANVAS * scale) * 0.5f
                            sim.applyPoke((change.position.x - ox) / scale, (change.position.y - oy) / scale, dragAmount.x)
                        }
                    }
                }
        } else {
            Modifier
        }

    Canvas(modifier = modifier.fillMaxSize().then(gestureMod)) {
        // Trigger frame invalidation
        val tickRead = frameNanos
        if (tickRead < 0L) return@Canvas
        val windOffset = Float.fromBits(latestWindOffset.toInt())
        val scale = min(size.width, size.height) / BAMBOO_CANVAS
        val ox = (size.width - BAMBOO_CANVAS * scale) * 0.5f
        val oy = (size.height - BAMBOO_CANVAS * scale) * 0.5f

        drawIntoCanvas { composeCanvas ->
            val c = composeCanvas.nativeCanvas
            c.save()
            c.translate(ox, oy)
            c.scale(scale, scale)
            renderBambooFrame(c, pack, sim, (stageProgress - 1f).coerceIn(0f, (sim.stages.size - 1).toFloat()), windOffset)
            c.restore()
        }
    }
}

private fun renderBambooFrame(
    c: android.graphics.Canvas,
    pack: RigSpritePack,
    sim: BambooSimulation,
    growth: Float,
    windOffset: Float,
) {
    val maxStage = sim.stages.size - 1
    val idxA = floor(growth).toInt().coerceIn(0, maxStage)
    val idxB = min(maxStage, idxA + 1)
    val frac = growth - idxA
    val ease = smoothstep01(frac)
    val stageA = sim.stages[idxA]
    val stageB = sim.stages[idxB]
    val fxScaleNow = lerpF(stageA.fxScale, stageB.fxScale, ease)
    val t = sim.simTime

    if (idxA == idxB || ease < 0.002f) {
        drawBambooStage(c, pack, sim, stageA, 1f, 1f, t, windOffset, drawBase = true, drawLip = true)
    } else if (ease > 0.998f) {
        drawBambooStage(c, pack, sim, stageB, 1f, 1f, t, windOffset, drawBase = true, drawLip = true)
    } else if (stageA.base.sprite == stageB.base.sprite) {
        drawBambooBase(c, pack, sim, stageA.base, 1f, isLip = false)
        val tipsA = drawBambooStage(c, pack, sim, stageA, 1f - ease, 1f, t, windOffset, drawBase = false, drawLip = false)
        val tipsB = drawBambooStage(c, pack, sim, stageB, ease, 0.94f + 0.06f * ease, t, windOffset, drawBase = false, drawLip = false)
        drawBambooBase(c, pack, sim, stageA.base, 1f, isLip = true)
        drawBambooFrontSmoke(c, pack, sim, stageA, tipsA, 1f - ease, t, windOffset)
        drawBambooFrontSmoke(c, pack, sim, stageB, tipsB, ease, t, windOffset)
    } else {
        drawBambooStage(c, pack, sim, stageA, 1f - ease, 1f, t, windOffset, drawBase = true, drawLip = true)
        drawBambooStage(c, pack, sim, stageB, ease, 0.92f + 0.08f * ease, t, windOffset, drawBase = true, drawLip = true)
    }

    drawBambooDripsAndGold(c, sim, sim.lastStepDt, t, windOffset, fxScaleNow)
}

private fun drawBambooBase(
    c: android.graphics.Canvas,
    pack: RigSpritePack,
    sim: BambooSimulation,
    b: BambooBaseSpec,
    alpha: Float,
    isLip: Boolean,
) {
    val bmp = pack.bitmaps[if (isLip) b.lip else b.sprite] ?: return
    if (alpha <= 0.004f) return
    val bh = bmp.height * (b.w / bmp.width)
    sim.bmpPaint.setAlphaUnit(alpha)
    drawBitmapPart(c, bmp, 0, 0, bmp.width, bmp.height, b.cx - b.w * 0.5f, b.by - bh, b.w, bh, sim.bmpPaint, sim.srcRect, sim.dstRect)
}

private fun drawBambooAnchored(
    c: android.graphics.Canvas,
    pack: RigSpritePack,
    sim: BambooSimulation,
    name: String,
    px: Float,
    py: Float,
    targetH: Float,
    restRot: Float,
    swayAng: Float,
    alpha: Float,
    cfg: BambooPartPhys?,
): Pair<Float, Float> {
    val bmp = pack.bitmaps[name] ?: return 0f to 0f
    if (alpha <= 0.004f) return 0f to 0f
    val scale = targetH / bmp.height
    val nw = bmp.width * scale
    val nh = bmp.height * scale
    val anc = sim.anchors[name] ?: BambooAnchor(0.5f, 0.97f)
    val axPx = anc.ax * nw
    val ayPx = anc.ay * nh
    val invScale = bmp.height / nh

    c.save()
    c.translate(px, py)
    c.rotate(restRot * RAD_TO_DEG)
    sim.bmpPaint.setAlphaUnit(alpha)

    if (cfg != null && cfg.rootFrac > 0f && abs(swayAng) > 0.0005f) {
        val spine = sim.buildBendSpine(ayPx, cfg.rootFrac, cfg.crownFrac, swayAng)
        val srcH = bmp.height
        val srcW = bmp.width
        val syRootTop = ((ayPx + spine.yRootTop) * invScale).toInt().coerceIn(0, srcH)
        val sh1 = srcH - syRootTop
        if (sh1 > 0) {
            drawBitmapPart(
                c,
                bmp,
                0,
                syRootTop,
                srcW,
                sh1,
                -axPx,
                spine.yRootTop,
                nw,
                nh - (ayPx + spine.yRootTop),
                sim.bmpPaint,
                sim.srcRect,
                sim.dstRect,
            )
        }
        for (k in 0 until BEND_SLICES) {
            val seg = spine.segs[k]
            val syTop = ((ayPx + seg.yTop) * invScale).toInt().coerceIn(0, srcH)
            val syBot = ((ayPx + seg.yBot) * invScale).toInt().coerceIn(0, srcH)
            val sh = syBot - syTop
            if (sh <= 0) continue
            val dh = (seg.yBot - seg.yTop) + 0.9f
            c.save()
            c.translate(seg.sx, seg.sy)
            c.rotate(seg.ang * RAD_TO_DEG)
            drawBitmapPart(
                c,
                bmp,
                0,
                syTop,
                srcW,
                sh,
                -axPx,
                -(seg.yBot - seg.yTop) - 0.45f,
                nw,
                dh,
                sim.bmpPaint,
                sim.srcRect,
                sim.dstRect,
            )
            c.restore()
        }
        val syCrownBot = ((ayPx + spine.yCrownBot) * invScale).toInt().coerceIn(0, srcH)
        if (syCrownBot > 0) {
            val dh3 = ayPx + spine.yCrownBot + 0.6f
            c.save()
            c.translate(spine.crownX, spine.crownY)
            c.rotate(swayAng * RAD_TO_DEG)
            drawBitmapPart(c, bmp, 0, 0, srcW, syCrownBot, -axPx, -dh3 + 0.6f, nw, dh3, sim.bmpPaint, sim.srcRect, sim.dstRect)
            c.restore()
        }
    } else {
        c.rotate(swayAng * RAD_TO_DEG)
        drawBitmapPart(c, bmp, 0, 0, bmp.width, bmp.height, -axPx, -ayPx, nw, nh, sim.bmpPaint, sim.srcRect, sim.dstRect)
    }
    c.restore()
    return nw to nh
}

private fun drawBambooSmoke(
    c: android.graphics.Canvas,
    pack: RigSpritePack,
    sim: BambooSimulation,
    name: String,
    px: Float,
    py: Float,
    targetH: Float,
    axFrac: Float,
    ayFrac: Float,
    rot: Float,
    flipX: Boolean,
    baseAlpha: Float,
    waveAmp: Float,
    speed: Float,
    phase: Float,
    t: Float,
    windOffset: Float,
    stageAlpha: Float,
) {
    val bmp = pack.bitmaps[name] ?: return
    val effectiveAlpha = baseAlpha * stageAlpha
    if (effectiveAlpha <= 0.008f) return
    val scale = targetH / bmp.height
    val nw = bmp.width * scale
    val nh = bmp.height * scale
    val ax = axFrac * nw
    val ay = ayFrac * nh
    val flip = if (flipX) -1f else 1f
    val slices = 18
    val breath = 0.87f + 0.13f * sin(t * speed * 0.7f + phase)
    val driftY = sin(t * speed * 0.55f + phase) * 3.8f

    c.save()
    c.translate(px, py + driftY)
    c.rotate(rot * RAD_TO_DEG)
    c.scale(flip, 1f)
    sim.bmpPaint.setAlphaUnit(min(1f, effectiveAlpha * breath))

    val natW = bmp.width
    val natH = bmp.height
    for (i in 0 until slices) {
        val sy0 = (i * natH) / slices
        val sy1 = ((i + 1) * natH) / slices
        val sh = sy1 - sy0
        if (sh <= 0) continue
        val dy0 = (sy0.toFloat() / natH) * nh
        val dh = (sh.toFloat() / natH) * nh
        val u = 1f - (i + 0.5f) / slices
        val wave = sin(u * 4.8f - t * speed + phase) * waveAmp * (0.15f + 0.85f * u)
        val windShear = windOffset * 0.55f * u * flip
        drawBitmapPart(c, bmp, 0, sy0, natW, sh, -ax + wave + windShear, -ay + dy0, nw, dh + 0.4f, sim.bmpPaint, sim.srcRect, sim.dstRect)
    }
    c.restore()
}

private fun drawBambooStage(
    c: android.graphics.Canvas,
    pack: RigSpritePack,
    sim: BambooSimulation,
    stage: BambooStageSpec,
    alpha: Float,
    emergeScale: Float,
    t: Float,
    windOffset: Float,
    drawBase: Boolean,
    drawLip: Boolean,
): Map<String, List<Pair<Float, Float>>> {
    if (alpha <= 0.004f) return emptyMap()
    if (drawBase) drawBambooBase(c, pack, sim, stage.base, alpha, isLip = false)

    for (p in stage.parts) {
        if (p.layer != "back") continue
        val cfg = BAMBOO_PART_PHYS[p.id]
        val st = sim.springs[p.id] ?: continue
        val (nw, nh) = drawBambooAnchored(c, pack, sim, p.sprite, p.px, p.py, p.h * emergeScale, p.rot, st.ang, alpha, cfg)
        for (ch in p.children) {
            val (wx, wy) = sim.localToWorld(p, nw, nh, cfg, st.ang, ch.ox, ch.oy)
            val cst = sim.springs[ch.id] ?: continue
            drawBambooAnchored(c, pack, sim, ch.sprite, wx, wy, ch.h * emergeScale, ch.rot, cst.ang - st.ang * 0.35f, alpha, null)
        }
    }

    stage.smokeBack.forEachIndexed { si, sm ->
        drawBambooSmoke(
            c,
            pack,
            sim,
            sm.sprite,
            sm.px,
            sm.py,
            sm.h,
            sm.ax,
            sm.ay,
            sm.rot,
            sm.flipX,
            sm.alpha,
            9f,
            1.15f + (si % 2) * 0.15f,
            0.6f + si * 1.4f,
            t,
            windOffset,
            alpha,
        )
    }

    val stageSmokeTips = HashMap<String, List<Pair<Float, Float>>>()
    for (p in stage.parts) {
        if (p.layer != "mid") continue
        val cfg = BAMBOO_PART_PHYS[p.id]
        val st = sim.springs[p.id] ?: continue
        val (nw, nh) = drawBambooAnchored(c, pack, sim, p.sprite, p.px, p.py, p.h * emergeScale, p.rot, st.ang, alpha, cfg)
        if (p.smokeTips.isNotEmpty()) {
            stageSmokeTips[p.id] = p.smokeTips.map { tip -> sim.localToWorld(p, nw, nh, cfg, st.ang, tip.ox, tip.oy) }
        }
        p.dripTips.forEachIndexed { ti, tip ->
            val rec = sim.liveDripMap["${p.id}_$ti"]
            if (rec != null && alpha > rec.weight) {
                val (wx, wy) = sim.localToWorld(p, nw, nh, cfg, st.ang, tip.ox, tip.oy)
                rec.x = wx
                rec.y = wy
                rec.weight = alpha
            }
        }
        for (ch in p.children) {
            val (wx, wy) = sim.localToWorld(p, nw, nh, cfg, st.ang, ch.ox, ch.oy)
            val cst = sim.springs[ch.id] ?: continue
            drawBambooAnchored(c, pack, sim, ch.sprite, wx, wy, ch.h * emergeScale, ch.rot, cst.ang - st.ang * 0.35f, alpha, null)
        }
    }

    if (drawLip) {
        drawBambooBase(c, pack, sim, stage.base, alpha, isLip = true)
        drawBambooFrontSmoke(c, pack, sim, stage, stageSmokeTips, alpha, t, windOffset)
    }
    return stageSmokeTips
}

private fun drawBambooFrontSmoke(
    c: android.graphics.Canvas,
    pack: RigSpritePack,
    sim: BambooSimulation,
    stage: BambooStageSpec,
    stageSmokeTips: Map<String, List<Pair<Float, Float>>>,
    alpha: Float,
    t: Float,
    windOffset: Float,
) {
    if (alpha <= 0.004f) return
    stage.smokeFront.forEachIndexed { si, sm ->
        if (sm.type == "brush") {
            val tip = stageSmokeTips[sm.partId]?.getOrNull(sm.tipIdx) ?: return@forEachIndexed
            drawBambooSmoke(
                c,
                pack,
                sim,
                "smoke_brush",
                tip.first + sm.dx,
                tip.second + sm.dy,
                sm.h,
                0.45f,
                0.96f,
                sm.rot,
                sm.flipX,
                sm.alpha,
                10f,
                1.4f + (si % 3) * 0.12f,
                0.3f + si * 1.3f,
                t,
                windOffset,
                alpha,
            )
        } else {
            drawBambooSmoke(
                c,
                pack,
                sim,
                sm.sprite,
                sm.px,
                sm.py,
                sm.h,
                sm.ax,
                sm.ay,
                sm.rot,
                sm.flipX,
                sm.alpha,
                if (sm.sprite == "smoke_sweep") 10f else 7f,
                1.05f + (si % 2) * 0.12f,
                0.5f + si * 1.1f,
                t,
                windOffset,
                alpha,
            )
        }
    }
}

private fun drawInkTeardrop(
    c: android.graphics.Canvas,
    sim: BambooSimulation,
    x: Float,
    y: Float,
    rx: Float,
    ry: Float,
    alpha: Float,
) {
    if (alpha <= 0.01f || rx <= 0.3f) return
    c.save()
    c.translate(x, y)
    sim.dropPath.reset()
    sim.dropPath.moveTo(0f, -ry * 1.55f)
    sim.dropPath.cubicTo(rx * 0.9f, -ry * 0.4f, rx * 1.1f, ry * 0.75f, 0f, ry)
    sim.dropPath.cubicTo(-rx * 1.1f, ry * 0.75f, -rx * 0.9f, -ry * 0.4f, 0f, -ry * 1.55f)
    sim.dropPath.close()
    sim.fxPaint.color = AndroidColor.argb((alpha * 255f).toInt().coerceIn(0, 255), 18, 17, 16)
    c.drawPath(sim.dropPath, sim.fxPaint)
    sim.fxPaint.color = AndroidColor.argb((alpha * 0.55f * 255f).toInt().coerceIn(0, 255), 218, 194, 132)
    sim.dstRect.set(-rx * 0.50f, ry * 0.12f - ry * 0.32f, -rx * 0.06f, ry * 0.12f + ry * 0.32f)
    c.drawOval(sim.dstRect, sim.fxPaint)
    c.restore()
}

private fun drawBambooDripsAndGold(
    c: android.graphics.Canvas,
    sim: BambooSimulation,
    dt: Float,
    t: Float,
    windOffset: Float,
    fxScaleNow: Float,
) {
    for (tip in sim.liveDripTips) {
        val w = tip.weight
        if (w <= 0.05f) continue
        tip.progress += dt * tip.rate
        val vis = min(1f, w)
        if (tip.progress >= 1f) {
            sim.fallingDrops.add(FallingDrop(tip.x, tip.y + 8.5f, windOffset * 0.25f, 28f, tip.maxR, 0.96f * vis))
            tip.progress = 0f
            tip.rate = 0.22f + Random.nextFloat() * 0.14f
        } else {
            val p = tip.progress
            val swell = p.toDouble().pow(0.65).toFloat()
            val stretch = p.toDouble().pow(2.2).toFloat() * 8.5f
            if (p > 0.35f) {
                sim.strokePaint.color = AndroidColor.argb(((0.85f * vis * (1f - p * 0.35f)) * 255f).toInt().coerceIn(0, 255), 18, 17, 16)
                sim.strokePaint.strokeWidth = max(0.7f, (1f - p) * 2.2f)
                c.drawLine(tip.x, tip.y - 1f, tip.x, tip.y + stretch, sim.strokePaint)
            }
            drawInkTeardrop(c, sim, tip.x, tip.y + stretch, tip.maxR * 0.85f * swell, tip.maxR * 1.25f * swell, 0.94f * vis)
        }
    }

    for (i in sim.fallingDrops.size - 1 downTo 0) {
        val d = sim.fallingDrops[i]
        d.vy += 320f * dt
        d.x += d.vx * dt
        d.y += d.vy * dt
        if (d.y > 778f) {
            sim.inkRipples.add(InkRipple(d.x, 782f + (Random.nextFloat() - 0.5f) * 10f, 4f, 1.5f, 0.55f))
            sim.fallingDrops.removeAt(i)
            continue
        }
        drawInkTeardrop(c, sim, d.x, d.y, d.r * 0.85f, d.r * 1.45f, d.alpha)
    }

    for (i in sim.inkRipples.size - 1 downTo 0) {
        val r = sim.inkRipples[i]
        r.rx += 34f * dt
        r.ry += 11f * dt
        r.alpha -= 0.45f * dt
        if (r.alpha <= 0.01f) {
            sim.inkRipples.removeAt(i)
            continue
        }
        sim.strokePaint.color = AndroidColor.argb((r.alpha * 255f).toInt().coerceIn(0, 255), 22, 22, 26)
        sim.strokePaint.strokeWidth = 1.4f
        sim.dstRect.set(r.x - r.rx, r.y - r.ry, r.x + r.rx, r.y + r.ry)
        c.drawOval(sim.dstRect, sim.strokePaint)
    }

    val goldAlpha = 0.48f * fxScaleNow
    if (goldAlpha > 0.02f) {
        for (m in sim.goldMotes) {
            val py = m.y - ((t * 10f * m.speed + m.phase * 40f) % 180f) + 90f
            val px = m.x + sin(t * 0.8f + m.phase) * 14f + windOffset * 0.25f
            val tw = 0.45f + 0.55f * sin(t * 2.2f + m.phase * 2f)
            sim.fxPaint.color = AndroidColor.argb(((goldAlpha * tw) * 255f).toInt().coerceIn(0, 255), 224, 190, 110)
            c.drawCircle(px, py, m.r, sim.fxPaint)
        }
    }
}
