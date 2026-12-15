package com.mamxanh.app.core.components.design.rigs

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import android.graphics.Color as AndroidColor

internal const val RIG_RAD_TO_DEG = (180.0 / PI).toFloat()

/**
 * Smooth slow glow-up and slow fade-out over [glowDurationSec] (default 3.0s),
 * followed by a completely faded rest gap of [glowGapSec] (default 2.0s) before the next glow.
 */
fun crucGlowEnvelope(
    realTimeSec: Float,
    glowDurationSec: Float = 3.0f,
    glowGapSec: Float = 2.0f,
): Float {
    val cycle = glowDurationSec + glowGapSec
    if (cycle <= 0f || glowDurationSec <= 0f) return 0f
    val local = ((realTimeSec % cycle) + cycle) % cycle
    if (local >= glowDurationSec) return 0f
    val s = sin((local / glowDurationSec) * PI.toFloat())
    return s * s
}

internal fun evalGlowPulse(
    simTime: Float,
    timeScale: Float,
    mode: String,
    durationSec: Float,
    gapSec: Float,
    strength: Float,
    freq: Float,
    phase: Float,
    baseLevel: Float,
    ampLevel: Float,
): Float =
    when (mode) {
        "envelope" -> {
            val realT = simTime / max(0.05f, timeScale)
            val env = crucGlowEnvelope(realT, durationSec, gapSec)
            min(1f, strength * (baseLevel + ampLevel * env))
        }
        "envelope_raw" -> {
            val realT = simTime / max(0.05f, timeScale)
            crucGlowEnvelope(realT, durationSec, gapSec) * strength
        }
        "sine" -> baseLevel + ampLevel * sin(simTime * freq + phase)
        else -> 1f
    }

internal class RigDrawScratch {
    val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    val addBmpPaint =
        Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD)
        }
    val fxPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    val addPaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD)
        }
    val strokePaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
        }
    val addStrokePaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD)
        }
    val srcRect = Rect()
    val dstRect = RectF()
    val path = Path()
}

internal data class WindHarmonic(
    val amp: Float,
    val freq: Float,
    val phase: Float,
    val useCos: Boolean = false,
)

internal data class WindProfile(
    val scaleMul: Float = 1f,
    val clampMax: Float = 2.5f,
    val bias: Float = 0f,
    val zeroThreshold: Float = 0.001f,
    val harmonics: List<WindHarmonic> = emptyList(),
) {
    fun sample(
        t: Float,
        windScale: Float,
        phaseShift: Float = 0f,
    ): Float {
        val eff = (windScale * scaleMul).coerceIn(0f, clampMax)
        if (eff <= zeroThreshold) return 0f
        var sum = bias
        for (h in harmonics) {
            val arg = t * h.freq + h.phase + phaseShift
            sum += h.amp * if (h.useCos) cos(arg) else sin(arg)
        }
        return sum * eff
    }
}

internal data class SpringDef(
    val id: String,
    val k: Float,
    val d: Float,
    val clampMin: Float,
    val clampMax: Float,
    val windMul: Float = 1f,
    val windTimeLag: Float = 0f,
    val windPhaseShift: Float = 0f,
    val useStageSway: Boolean = false,
    val stageSwayPow: Float = 1f,
    val oscAmp: Float = 0f,
    val oscFreq: Float = 0f,
    val oscPhase: Float = 0f,
    val oscWindBase: Float = 1f,
    val oscWindMul: Float = 0f,
    val oscWindCap: Float = 10f,
    val osc2Amp: Float = 0f,
    val osc2Freq: Float = 0f,
    val osc2Phase: Float = 0f,
    val parentId: String? = null,
    val parentAccGain: Float = 0f,
    val parentVelGain: Float = 0f,
    val targetClamp: Float = 10f,
)

internal class SpringState(
    val def: SpringDef,
) {
    var angle: Float = 0f
    var vel: Float = 0f
    var prevVel: Float = 0f
    var prevAngle: Float = 0f
    var acc: Float = 0f
    var angVelDelta: Float = 0f
}

internal data class BendSpineSeg(
    val sx: Float,
    val sy: Float,
    val ang: Float,
    val yBot: Float,
    val yTop: Float,
)

internal data class BendTransform(
    val x0: Float,
    val y0: Float,
    val nw: Float,
    val nh: Float,
    val axPx: Float,
    val ayPx: Float,
    val pivotX: Float,
    val pivotY: Float,
    val rootY: Float,
    val crownY: Float,
    val crownPivX: Float,
    val crownPivY: Float,
    val crownDx: Float,
    val crownDy: Float,
    val theta: Float,
    val bendDxMul: Float,
    val bendDyMul: Float,
    val bendMode: String,
    val rot: Float = 0f,
    val spineSegs: List<BendSpineSeg> = emptyList(),
    val spineSliceH: Float = 1f,
    val spineRootTop: Float = 0f,
    val spineCrownBot: Float = 0f,
) {
    fun applyCrownToCanvas(c: Canvas) {
        c.translate(crownPivX, crownPivY)
        c.rotate(theta * RIG_RAD_TO_DEG)
    }

    fun mapCrownUv(
        u: Float,
        v: Float,
    ): Pair<Float, Float> {
        val lx = (u - 0.5f) * nw
        val ly = v * nh - (crownY - y0)
        val cs = cos(theta)
        val sn = sin(theta)
        return (crownPivX + lx * cs - ly * sn) to (crownPivY + lx * sn + ly * cs)
    }

    fun mapCrownOffset(
        nx: Float,
        ny: Float,
    ): Pair<Float, Float> {
        val lx = (x0 + nx * nw) - pivotX
        val ly = (y0 + ny * nh) - crownY
        val cs = cos(theta)
        val sn = sin(theta)
        return (crownPivX + lx * cs - ly * sn) to (crownPivY + lx * sn + ly * cs)
    }

    fun evalNormalizedPoint(
        nx: Float,
        ny: Float,
    ): Triple<Float, Float, Float> {
        if (bendMode == "spine_stalk" && spineSegs.isNotEmpty() && abs(theta) > 1e-6f) {
            val lx = nx * nw
            val ly = ny * nh
            val dx: Float
            val dy: Float
            val ang: Float
            if (ly >= spineRootTop) {
                dx = lx
                dy = ly
                ang = 0f
            } else if (ly <= spineCrownBot) {
                val relY = ly - spineCrownBot
                val cs = cos(theta)
                val sn = sin(theta)
                dx = crownDx + lx * cs - relY * sn
                dy = crownDy + lx * sn + relY * cs
                ang = theta
            } else {
                val k = floor((spineRootTop - ly) / spineSliceH).toInt().coerceIn(0, spineSegs.lastIndex)
                val seg = spineSegs[k]
                val relY = ly - seg.yBot
                val cs = cos(seg.ang)
                val sn = sin(seg.ang)
                dx = seg.sx + lx * cs - relY * sn
                dy = seg.sy + lx * sn + relY * cs
                ang = seg.ang
            }
            val cr = cos(rot)
            val sr = sin(rot)
            return Triple(pivotX + dx * cr - dy * sr, pivotY + dx * sr + dy * cr, ang)
        }
        val bendH = max(1f, rootY - crownY)
        val lx = x0 + nx * nw - pivotX
        val ly = y0 + ny * nh
        if (ly >= rootY) return Triple(x0 + nx * nw, ly, 0f)
        if (ly >= crownY) {
            val t = (rootY - ly) / bendH
            val ang =
                when (bendMode) {
                    "linear" -> theta * t
                    "cubic" -> theta * (t * t * (1.5f - 0.5f * t))
                    else -> theta * smoothstep01(t)
                }
            val dx =
                if (bendMode == "linear") {
                    bendH * theta * bendDxMul * t * t
                } else {
                    sin(theta) * bendH * bendDxMul * t * t
                }
            val dy =
                if (bendMode == "linear") {
                    0f
                } else {
                    (1f - cos(theta)) * bendH * bendDyMul * t * t
                }
            return Triple(pivotX + dx + lx * cos(ang), ly + dy + lx * sin(ang), ang)
        }
        val relY = ly - crownY
        val cs = cos(theta)
        val sn = sin(theta)
        return Triple(crownPivX + lx * cs - relY * sn, crownPivY + lx * sn + relY * cs, theta)
    }
}

internal fun drawSimpleSprite(
    c: Canvas,
    bmp: Bitmap,
    scratch: RigDrawScratch,
    cx: Float,
    cy: Float,
    w: Float,
    h: Float,
    ax: Float = 0.5f,
    ay: Float = 0.5f,
    angleRad: Float = 0f,
    sx: Float = 1f,
    sy: Float = 1f,
    alpha: Float = 1f,
    additive: Boolean = false,
) {
    if (alpha <= 0.003f || w <= 0f || h <= 0f) return
    val paint = if (additive) scratch.addBmpPaint else scratch.bmpPaint
    paint.setAlphaUnit(alpha)
    c.save()
    c.translate(cx, cy)
    if (angleRad != 0f) c.rotate(angleRad * RIG_RAD_TO_DEG)
    if (sx != 1f || sy != 1f) c.scale(sx, sy)
    drawBitmapPart(c, bmp, 0, 0, bmp.width, bmp.height, -ax * w, -ay * h, w, h, paint, scratch.srcRect, scratch.dstRect)
    c.restore()
}

internal fun computeAndDraw3ZoneBentSprite(
    c: Canvas,
    bmp: Bitmap,
    scratch: RigDrawScratch,
    pivotX: Float,
    pivotY: Float,
    nw: Float,
    nh: Float,
    ax: Float,
    ay: Float,
    rot: Float,
    rootFrac: Float,
    crownFrac: Float,
    theta: Float,
    alpha: Float,
    slices: Int = 16,
    bendDxMul: Float = 0.52f,
    bendDyMul: Float = 0.25f,
    bendMode: String = "smoothstep",
    drawNow: Boolean = true,
): BendTransform {
    val iw = bmp.width
    val ih = bmp.height
    val axPx = ax * nw
    val ayPx = ay * nh
    val x0 = pivotX - axPx
    val y0 = pivotY - ayPx

    if (bendMode == "spine_stalk") {
        val yRootTop = -ayPx * rootFrac
        val yCrownBot = -ayPx * crownFrac
        val span = max(1f, yRootTop - yCrownBot)
        val sliceH = span / slices
        val segs = ArrayList<BendSpineSeg>(slices)
        var sx = 0f
        var sy = yRootTop
        for (k in 0 until slices) {
            val uMid = (k + 0.5f) / slices
            val ang = theta * smoothstep01(uMid)
            val yBot = yRootTop - k * sliceH
            val yTop = yBot - sliceH
            segs.add(BendSpineSeg(sx, sy, ang, yBot, yTop))
            sx += sin(ang) * sliceH
            sy -= cos(ang) * sliceH
        }
        val xf =
            BendTransform(
                x0 = x0,
                y0 = y0,
                nw = nw,
                nh = nh,
                axPx = axPx,
                ayPx = ayPx,
                pivotX = pivotX,
                pivotY = pivotY,
                rootY = pivotY + yRootTop,
                crownY = pivotY + yCrownBot,
                crownPivX = pivotX + sx,
                crownPivY = pivotY + sy,
                crownDx = sx,
                crownDy = sy,
                theta = theta,
                bendDxMul = bendDxMul,
                bendDyMul = bendDyMul,
                bendMode = bendMode,
                rot = rot,
                spineSegs = segs,
                spineSliceH = sliceH,
                spineRootTop = yRootTop,
                spineCrownBot = yCrownBot,
            )
        if (!drawNow || alpha <= 0.003f) return xf
        val invScale = ih / nh
        c.save()
        c.translate(pivotX, pivotY)
        c.rotate(rot * RIG_RAD_TO_DEG)
        scratch.bmpPaint.setAlphaUnit(alpha)
        if (rootFrac > 0f && abs(theta) > 0.0005f) {
            val syRootTop = ((ayPx + yRootTop) * invScale).toInt().coerceIn(0, ih)
            val sh1 = ih - syRootTop
            if (sh1 > 0) {
                drawBitmapPart(
                    c,
                    bmp,
                    0,
                    syRootTop,
                    iw,
                    sh1,
                    -axPx,
                    yRootTop,
                    nw,
                    nh - (ayPx + yRootTop),
                    scratch.bmpPaint,
                    scratch.srcRect,
                    scratch.dstRect,
                )
            }
            for (seg in segs) {
                val syTop = ((ayPx + seg.yTop) * invScale).toInt().coerceIn(0, ih)
                val syBot = ((ayPx + seg.yBot) * invScale).toInt().coerceIn(0, ih)
                val sh = syBot - syTop
                if (sh <= 0) continue
                val dh = (seg.yBot - seg.yTop) + 0.9f
                c.save()
                c.translate(seg.sx, seg.sy)
                c.rotate(seg.ang * RIG_RAD_TO_DEG)
                drawBitmapPart(
                    c,
                    bmp,
                    0,
                    syTop,
                    iw,
                    sh,
                    -axPx,
                    -(seg.yBot - seg.yTop) - 0.45f,
                    nw,
                    dh,
                    scratch.bmpPaint,
                    scratch.srcRect,
                    scratch.dstRect,
                )
                c.restore()
            }
            val syCrownBot = ((ayPx + yCrownBot) * invScale).toInt().coerceIn(0, ih)
            if (syCrownBot > 0) {
                val dh3 = ayPx + yCrownBot + 0.6f
                c.save()
                c.translate(sx, sy)
                c.rotate(theta * RIG_RAD_TO_DEG)
                drawBitmapPart(
                    c,
                    bmp,
                    0,
                    0,
                    iw,
                    syCrownBot,
                    -axPx,
                    -dh3 + 0.6f,
                    nw,
                    dh3,
                    scratch.bmpPaint,
                    scratch.srcRect,
                    scratch.dstRect,
                )
                c.restore()
            }
        } else {
            c.rotate(theta * RIG_RAD_TO_DEG)
            drawBitmapPart(c, bmp, 0, 0, iw, ih, -axPx, -ayPx, nw, nh, scratch.bmpPaint, scratch.srcRect, scratch.dstRect)
        }
        c.restore()
        return xf
    }

    val rootY = y0 + nh * rootFrac
    val crownY = y0 + nh * crownFrac
    val bendH = max(1f, rootY - crownY)

    if (bendMode == "integrated") {
        val sliceH = bendH / slices
        var curDx = 0f
        var curDy = 0f
        val dxs = FloatArray(slices)
        val dys = FloatArray(slices)
        val angs = FloatArray(slices)
        for (i in 0 until slices) {
            val ang = theta * smoothstep01((i + 0.5f) / slices)
            curDx += sin(ang) * sliceH
            curDy += (1f - cos(ang)) * sliceH
            angs[i] = ang
            dxs[i] = curDx
            dys[i] = curDy
        }
        val xf =
            BendTransform(
                x0 = x0,
                y0 = y0,
                nw = nw,
                nh = nh,
                axPx = axPx,
                ayPx = ayPx,
                pivotX = pivotX,
                pivotY = pivotY,
                rootY = rootY,
                crownY = crownY,
                crownPivX = x0 + nw * 0.5f + curDx,
                crownPivY = crownY + curDy,
                crownDx = curDx,
                crownDy = curDy,
                theta = theta,
                bendDxMul = bendDxMul,
                bendDyMul = bendDyMul,
                bendMode = bendMode,
            )
        if (!drawNow || alpha <= 0.003f) return xf
        val sRootY = (ih * rootFrac).toInt().coerceIn(0, ih)
        val sCrownY = (ih * crownFrac).toInt().coerceIn(0, ih)
        scratch.bmpPaint.setAlphaUnit(alpha)
        if (sRootY < ih) {
            drawBitmapPart(
                c,
                bmp,
                0,
                sRootY,
                iw,
                ih - sRootY,
                x0,
                rootY,
                nw,
                nh * (1f - rootFrac),
                scratch.bmpPaint,
                scratch.srcRect,
                scratch.dstRect,
            )
        }
        for (i in 0 until slices) {
            val dy1 = nh * rootFrac - i * sliceH
            val dy0 = max(nh * crownFrac, nh * rootFrac - (i + 1) * sliceH - 1.5f)
            val dh = dy1 - dy0
            if (dh <= 0.2f) continue
            val sy0 = ((dy0 / nh) * ih).toInt().coerceIn(0, ih - 1)
            val sh = max(1, ((dh / nh) * ih).toInt().coerceAtMost(ih - sy0))
            c.save()
            c.translate(x0 + nw * 0.5f + dxs[i], y0 + dy1 + dys[i])
            c.rotate(angs[i] * RIG_RAD_TO_DEG)
            drawBitmapPart(c, bmp, 0, sy0, iw, sh, -nw * 0.5f, -dh, nw, dh + 0.8f, scratch.bmpPaint, scratch.srcRect, scratch.dstRect)
            c.restore()
        }
        c.save()
        xf.applyCrownToCanvas(c)
        drawBitmapPart(
            c,
            bmp,
            0,
            0,
            iw,
            min(ih, sCrownY + 3),
            -nw * 0.5f,
            -(nh * crownFrac),
            nw,
            nh * crownFrac + 2f,
            scratch.bmpPaint,
            scratch.srcRect,
            scratch.dstRect,
        )
        c.restore()
        return xf
    }

    val crownDx = if (bendMode == "linear") bendH * theta * bendDxMul else sin(theta) * bendH * bendDxMul
    val crownDy = if (bendMode == "linear") 0f else (1f - cos(theta)) * bendH * bendDyMul
    val crownPivX = pivotX + crownDx
    val crownPivY = crownY + crownDy
    val xf =
        BendTransform(
            x0 = x0,
            y0 = y0,
            nw = nw,
            nh = nh,
            axPx = axPx,
            ayPx = ayPx,
            pivotX = pivotX,
            pivotY = pivotY,
            rootY = rootY,
            crownY = crownY,
            crownPivX = crownPivX,
            crownPivY = crownPivY,
            crownDx = crownDx,
            crownDy = crownDy,
            theta = theta,
            bendDxMul = bendDxMul,
            bendDyMul = bendDyMul,
            bendMode = bendMode,
        )
    if (!drawNow || alpha <= 0.003f) return xf

    scratch.bmpPaint.setAlphaUnit(alpha)
    val rySrc = (rootFrac * ih).roundToInt().coerceIn(0, ih)
    val cySrc = (crownFrac * ih).roundToInt().coerceIn(0, rySrc)

    if (rySrc < ih) {
        drawBitmapPart(
            c,
            bmp,
            0,
            rySrc,
            iw,
            ih - rySrc,
            x0,
            rootY,
            nw,
            nh * (1f - rootFrac),
            scratch.bmpPaint,
            scratch.srcRect,
            scratch.dstRect,
        )
    }

    val srcBand = max(1, rySrc - cySrc).toFloat()
    val dstBand = bendH
    for (i in 0 until slices) {
        val t0 = i.toFloat() / slices
        val t1 = (i + 1).toFloat() / slices
        val sy0 = max(0f, cySrc + t0 * srcBand - 1.5f)
        val sy1 = min(ih.toFloat(), cySrc + t1 * srcBand + 1.5f)
        val sh = max(1f, sy1 - sy0)
        val dy0 = crownY + (sy0 - cySrc) / srcBand * dstBand
        val dh = (sh / srcBand) * dstBand
        val tm = 1f - 0.5f * (t0 + t1)
        val sTheta =
            when (bendMode) {
                "linear" -> theta * tm
                "cubic" -> theta * (tm * tm * (1.5f - 0.5f * tm))
                else -> theta * smoothstep01(tm)
            }
        val sDx = crownDx * (tm * tm)
        val sDy = crownDy * (tm * tm)
        c.save()
        c.translate(pivotX + sDx, dy0 + dh * 0.5f + sDy)
        c.rotate(sTheta * RIG_RAD_TO_DEG)
        drawBitmapPart(
            c,
            bmp,
            0,
            sy0.toInt().coerceIn(0, ih - 1),
            iw,
            sh.roundToInt().coerceIn(1, ih - sy0.toInt().coerceIn(0, ih - 1)),
            -axPx,
            -dh * 0.5f,
            nw,
            dh,
            scratch.bmpPaint,
            scratch.srcRect,
            scratch.dstRect,
        )
        c.restore()
    }

    if (cySrc > 0) {
        val crownSrcH = min(ih, cySrc + 2)
        c.save()
        c.translate(crownPivX, crownPivY)
        c.rotate(theta * RIG_RAD_TO_DEG)
        drawBitmapPart(
            c,
            bmp,
            0,
            0,
            iw,
            crownSrcH,
            -axPx,
            -(crownFrac * nh),
            nw,
            (crownSrcH.toFloat() / ih) * nh,
            scratch.bmpPaint,
            scratch.srcRect,
            scratch.dstRect,
        )
        c.restore()
    }
    return xf
}

internal fun drawVerticalWaveStrip(
    c: Canvas,
    bmp: Bitmap,
    scratch: RigDrawScratch,
    px: Float,
    py: Float,
    nw: Float,
    nh: Float,
    axFrac: Float,
    ayFrac: Float,
    rot: Float,
    flipX: Boolean,
    alpha: Float,
    waveAmp: Float,
    waveFreq: Float,
    speed: Float,
    phase: Float,
    t: Float,
    windShearPx: Float,
    slices: Int = 18,
    driftAmpY: Float = 0f,
    breathAmp: Float = 0f,
) {
    if (alpha <= 0.005f) return
    val ax = axFrac * nw
    val ay = ayFrac * nh
    val flip = if (flipX) -1f else 1f
    val breath = if (breathAmp > 0f) (1f - breathAmp) + breathAmp * sin(t * speed * 0.7f + phase) else 1f
    val driftY = if (driftAmpY > 0f) sin(t * speed * 0.55f + phase) * driftAmpY else 0f

    c.save()
    c.translate(px, py + driftY)
    if (rot != 0f) c.rotate(rot * RIG_RAD_TO_DEG)
    if (flipX) c.scale(flip, 1f)
    scratch.bmpPaint.setAlphaUnit(min(1f, alpha * breath))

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
        val wave = sin(u * waveFreq - t * speed + phase) * waveAmp * (0.15f + 0.85f * u)
        val shear = windShearPx * u * flip
        drawBitmapPart(
            c,
            bmp,
            0,
            sy0,
            natW,
            sh,
            -ax + wave + shear,
            -ay + dy0,
            nw,
            dh + 0.5f,
            scratch.bmpPaint,
            scratch.srcRect,
            scratch.dstRect,
        )
    }
    c.restore()
}

internal fun drawHorizontalWaveRibbon(
    c: Canvas,
    bmp: Bitmap,
    scratch: RigDrawScratch,
    nw: Float,
    nh: Float,
    dir: Float,
    ampPx: Float,
    speed: Float,
    t: Float,
    alpha: Float,
    slices: Int = 44,
) {
    if (alpha <= 0.005f) return
    val iw = bmp.width
    val ih = bmp.height
    scratch.bmpPaint.setAlphaUnit(alpha)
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
        val wy = sin(u0 * PI.toFloat() * 2f - dir * t * speed) * ampPx * env
        val dx = -nw * 0.5f + u0 * nw
        val dw = (u1 - u0) * nw + 0.8f
        drawBitmapPart(c, bmp, sx0, 0, sx1 - sx0, ih, dx, -nh * 0.5f + wy, dw, nh, scratch.bmpPaint, scratch.srcRect, scratch.dstRect)
    }
}

internal fun drawPinnedCurtainStrip(
    c: Canvas,
    bmp: Bitmap,
    scratch: RigDrawScratch,
    lx: Float,
    ly: Float,
    cw: Float,
    ch: Float,
    angle: Float,
    phase: Float,
    amp: Float,
    windStr: Float,
    pinFrac: Float,
    t: Float,
    alpha: Float,
    strips: Int = 12,
) {
    if (alpha <= 0.005f) return
    val iw = bmp.width
    val ih = bmp.height
    val srcStep = ih.toFloat() / strips
    val dstStep = ch / strips
    val cx = lx + cw * 0.5f
    scratch.bmpPaint.setAlphaUnit(alpha)
    for (i in 0 until strips) {
        val u = (i + 0.5f) / strips
        var dx = 0f
        var dy = 0f
        var localA = 0f
        if (u > pinFrac) {
            val s = (u - pinFrac) / (1f - pinFrac)
            val ease = s * s
            val wave = sin(t * 2.6f - s * 3f + phase * 2.1f) * (ch * 0.01f * min(1.6f, windStr) * amp * ease)
            dx = sin(angle) * ch * 0.52f * ease + wave
            dy = (1f - cos(angle)) * ch * 0.08f * ease
            localA = angle * (s * s * (1.5f - 0.5f * s))
        }
        val sy = max(0, (i * srcStep - 1f).toInt())
        val sh = min(ih - sy, (srcStep + 2f).roundToInt()).coerceAtLeast(1)
        val dstMidY = ly + (i + 0.5f) * dstStep
        c.save()
        c.translate(cx + dx, dstMidY + dy)
        if (abs(localA) > 1e-4f) c.rotate(localA * RIG_RAD_TO_DEG)
        drawBitmapPart(
            c,
            bmp,
            0,
            sy,
            iw,
            sh,
            -cw * 0.5f,
            -dstStep * 0.5f - 0.7f,
            cw,
            dstStep + 1.4f,
            scratch.bmpPaint,
            scratch.srcRect,
            scratch.dstRect,
        )
        c.restore()
    }
}

internal fun evalPinnedCurtainOffset(
    u: Float,
    ch: Float,
    angle: Float,
    phase: Float,
    amp: Float,
    windStr: Float,
    pinFrac: Float,
    t: Float,
): Pair<Float, Float> {
    if (u <= pinFrac) return 0f to 0f
    val s = (u - pinFrac) / (1f - pinFrac)
    val ease = s * s
    val wave = sin(t * 2.6f - s * 3f + phase * 2.1f) * (ch * 0.01f * min(1.6f, windStr) * amp * ease)
    return (sin(angle) * ch * 0.52f * ease + wave) to ((1f - cos(angle)) * ch * 0.08f * ease)
}

internal fun drawRadialGlowFx(
    c: Canvas,
    scratch: RigDrawScratch,
    cx: Float,
    cy: Float,
    rx: Float,
    ry: Float,
    alpha: Float,
    rgbStops: IntArray,
    alphaStops: FloatArray,
    posStops: FloatArray,
    additive: Boolean,
) {
    if (alpha <= 0.005f || rx <= 1f || ry <= 1f) return
    val paint = if (additive) scratch.addPaint else scratch.fxPaint
    val colors =
        IntArray(rgbStops.size) { i ->
            val rgb = rgbStops[i]
            val a = (alpha * alphaStops[i] * 255f).toInt().coerceIn(0, 255)
            AndroidColor.argb(a, AndroidColor.red(rgb), AndroidColor.green(rgb), AndroidColor.blue(rgb))
        }
    c.save()
    c.translate(cx, cy)
    if (abs(ry - rx) > 0.5f) c.scale(1f, ry / max(1f, rx))
    paint.shader = RadialGradient(0f, 0f, max(2f, rx), colors, posStops, Shader.TileMode.CLAMP)
    c.drawCircle(0f, 0f, rx, paint)
    paint.shader = null
    c.restore()
}

internal fun drawFourPointStarFx(
    c: Canvas,
    scratch: RigDrawScratch,
    x: Float,
    y: Float,
    radius: Float,
    alpha: Float,
    rgbCore: Int,
    rgbHalo: Int,
    withHalo: Boolean,
    additive: Boolean,
) {
    if (alpha <= 0.01f || radius <= 0.5f) return
    val paint = if (additive) scratch.addPaint else scratch.fxPaint
    if (withHalo) {
        val haloR = max(2f, radius * 2.8f)
        paint.shader =
            RadialGradient(
                x,
                y,
                haloR,
                intArrayOf(
                    AndroidColor.argb(
                        (0.90f * alpha * 255f).toInt().coerceIn(0, 255),
                        AndroidColor.red(rgbCore),
                        AndroidColor.green(rgbCore),
                        AndroidColor.blue(rgbCore),
                    ),
                    AndroidColor.argb(
                        (0.36f * alpha * 255f).toInt().coerceIn(0, 255),
                        AndroidColor.red(rgbHalo),
                        AndroidColor.green(rgbHalo),
                        AndroidColor.blue(rgbHalo),
                    ),
                    AndroidColor.argb(0, AndroidColor.red(rgbHalo), AndroidColor.green(rgbHalo), AndroidColor.blue(rgbHalo)),
                ),
                floatArrayOf(0f, 0.4f, 1f),
                Shader.TileMode.CLAMP,
            )
        c.drawCircle(x, y, haloR, paint)
        paint.shader = null
        paint.color =
            AndroidColor.argb(
                (alpha * 255f).toInt().coerceIn(0, 255),
                AndroidColor.red(rgbCore),
                AndroidColor.green(rgbCore),
                AndroidColor.blue(rgbCore),
            )
        val inner = radius * 0.28f
        scratch.path.reset()
        for (i in 0 until 8) {
            val ang = i * (PI.toFloat() / 4f)
            val rad = if (i % 2 == 0) radius else inner
            val px = x + cos(ang) * rad
            val py = y + sin(ang) * rad
            if (i == 0) scratch.path.moveTo(px, py) else scratch.path.lineTo(px, py)
        }
        scratch.path.close()
        c.drawPath(scratch.path, paint)
    } else {
        c.save()
        c.translate(x, y)
        paint.shader = null
        paint.color =
            AndroidColor.argb(
                (alpha * 255f).toInt().coerceIn(0, 255),
                AndroidColor.red(rgbCore),
                AndroidColor.green(rgbCore),
                AndroidColor.blue(rgbCore),
            )
        scratch.path.reset()
        scratch.path.moveTo(0f, -radius)
        scratch.path.quadTo(radius * 0.14f, -radius * 0.14f, radius * 0.72f, 0f)
        scratch.path.quadTo(radius * 0.14f, radius * 0.14f, 0f, radius)
        scratch.path.quadTo(-radius * 0.14f, radius * 0.14f, -radius * 0.72f, 0f)
        scratch.path.quadTo(-radius * 0.14f, -radius * 0.14f, 0f, -radius)
        c.drawPath(scratch.path, paint)
        c.restore()
    }
}

internal fun drawSolarRaysFx(
    c: Canvas,
    scratch: RigDrawScratch,
    cx: Float,
    cy: Float,
    maxR: Float,
    t: Float,
    alpha: Float,
    rays: Int = 10,
) {
    if (alpha <= 0.01f) return
    c.save()
    c.translate(cx, cy)
    for (i in 0 until rays) {
        val baseAng = (i.toFloat() / rays) * (2f * PI.toFloat()) + t * 0.14f * (if (i % 2 == 0) 1f else -0.7f)
        val shimmer = 0.52f + 0.48f * sin(t * 1.7f + i * 1.9f)
        val rLen = maxR * (0.78f + 0.26f * sin(t * 1.1f + i * 2.3f))
        val spread = 0.075f + 0.03f * (i % 3)
        c.save()
        c.rotate(baseAng * RIG_RAD_TO_DEG)
        scratch.addPaint.shader =
            LinearGradient(
                0f,
                0f,
                rLen,
                0f,
                intArrayOf(
                    AndroidColor.argb((0.26f * shimmer * alpha * 255f).toInt().coerceIn(0, 255), 255, 240, 175),
                    AndroidColor.argb((0.12f * shimmer * alpha * 255f).toInt().coerceIn(0, 255), 255, 178, 52),
                    AndroidColor.argb(0, 255, 120, 10),
                ),
                floatArrayOf(0f, 0.45f, 1f),
                Shader.TileMode.CLAMP,
            )
        scratch.path.reset()
        scratch.path.moveTo(0f, 0f)
        scratch.path.lineTo(rLen, -rLen * spread)
        scratch.path.lineTo(rLen, rLen * spread)
        scratch.path.close()
        c.drawPath(scratch.path, scratch.addPaint)
        scratch.addPaint.shader = null
        c.restore()
    }
    c.restore()
}

internal fun drawOrbitalRing3DFx(
    c: Canvas,
    scratch: RigDrawScratch,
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
    c.rotate(tilt * RIG_RAD_TO_DEG)
    for (i in 0 until segs) {
        val a0 = lerpF(startAng, endAng, i.toFloat() / segs)
        val a1 = lerpF(startAng, endAng, (i + 1).toFloat() / segs)
        val mid = 0.5f * (a0 + a1)
        val wave = 0.62f + 0.38f * sin(mid * 3f - dir * tSec * 3.4f)
        val depthFade = if (isFront) 0.85f else 0.48f
        val segAlpha = (alpha * depthFade * wave * 255f).toInt().coerceIn(0, 255)
        scratch.addStrokePaint.color =
            AndroidColor.argb(segAlpha, 255, (195 + 50 * wave).toInt().coerceAtMost(255), (85 + 95 * wave).toInt().coerceAtMost(255))
        scratch.addStrokePaint.strokeWidth = thick * (0.42f + 0.35f * wave)
        c.drawLine(cos(a0) * rx, sin(a0) * ry, cos(a1) * rx, sin(a1) * ry, scratch.addStrokePaint)
    }
    c.restore()
}

internal fun drawFlameLickFx(
    c: Canvas,
    scratch: RigDrawScratch,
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
    scratch.addPaint.shader =
        LinearGradient(
            x,
            y,
            x + sway,
            y - fh,
            intArrayOf(
                AndroidColor.argb((0.52f * alpha * 255f).toInt().coerceIn(0, 255), 255, 226, 115),
                AndroidColor.argb((0.35f * alpha * 255f).toInt().coerceIn(0, 255), 255, 130, 24),
                AndroidColor.argb(0, 255, 70, 0),
            ),
            floatArrayOf(0f, 0.45f, 1f),
            Shader.TileMode.CLAMP,
        )
    scratch.path.reset()
    scratch.path.moveTo(x - w * 0.5f, y)
    scratch.path.quadTo(x - w * 0.35f + sway * 0.4f, y - fh * 0.55f, x + sway, y - fh)
    scratch.path.quadTo(x + w * 0.45f + sway * 0.35f, y - fh * 0.45f, x + w * 0.5f, y)
    scratch.path.close()
    c.drawPath(scratch.path, scratch.addPaint)
    scratch.addPaint.shader = null
}

internal fun drawInkTeardropFx(
    c: Canvas,
    scratch: RigDrawScratch,
    x: Float,
    y: Float,
    rx: Float,
    ry: Float,
    alpha: Float,
) {
    if (alpha <= 0.01f || rx <= 0.3f) return
    c.save()
    c.translate(x, y)
    scratch.path.reset()
    scratch.path.moveTo(0f, -ry * 1.55f)
    scratch.path.cubicTo(rx * 0.9f, -ry * 0.4f, rx * 1.1f, ry * 0.75f, 0f, ry)
    scratch.path.cubicTo(-rx * 1.1f, ry * 0.75f, -rx * 0.9f, -ry * 0.4f, 0f, -ry * 1.55f)
    scratch.path.close()
    scratch.fxPaint.shader = null
    scratch.fxPaint.color = AndroidColor.argb((alpha * 255f).toInt().coerceIn(0, 255), 18, 17, 16)
    c.drawPath(scratch.path, scratch.fxPaint)
    scratch.fxPaint.color = AndroidColor.argb((alpha * 0.55f * 255f).toInt().coerceIn(0, 255), 218, 194, 132)
    scratch.dstRect.set(-rx * 0.50f, ry * 0.12f - ry * 0.32f, -rx * 0.06f, ry * 0.12f + ry * 0.32f)
    c.drawOval(scratch.dstRect, scratch.fxPaint)
    c.restore()
}

internal fun drawDewdropFx(
    c: Canvas,
    scratch: RigDrawScratch,
    x: Float,
    y: Float,
    r: Float,
    alpha: Float,
    stretch: Float,
) {
    if (alpha <= 0.02f || r <= 0.3f) return
    c.save()
    c.translate(x, y)
    c.scale(1f, stretch)
    scratch.fxPaint.shader =
        RadialGradient(
            -r * 0.28f,
            -r * 0.25f,
            max(1f, r * 1.15f),
            intArrayOf(
                AndroidColor.argb((alpha * 0.98f * 255f).toInt().coerceIn(0, 255), 255, 255, 255),
                AndroidColor.argb((alpha * 0.82f * 255f).toInt().coerceIn(0, 255), 195, 228, 255),
                AndroidColor.argb((alpha * 0.55f * 255f).toInt().coerceIn(0, 255), 128, 165, 230),
            ),
            floatArrayOf(0.1f, 0.5f, 1f),
            Shader.TileMode.CLAMP,
        )
    c.drawCircle(0f, 0f, r, scratch.fxPaint)
    scratch.fxPaint.shader = null
    scratch.strokePaint.color = AndroidColor.argb((alpha * 0.55f * 255f).toInt().coerceIn(0, 255), 92, 118, 178)
    scratch.strokePaint.strokeWidth = 0.9f
    c.drawCircle(0f, 0f, r, scratch.strokePaint)
    c.restore()
}
