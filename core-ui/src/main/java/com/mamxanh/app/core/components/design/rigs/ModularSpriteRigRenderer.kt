package com.mamxanh.app.core.components.design.rigs

import android.util.LruCache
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
import androidx.compose.ui.platform.LocalContext
import org.json.JSONObject
import kotlin.math.min

internal data class ModularRigManifest(
    val rigFormat: String,
    val canvasSize: Float,
    val timeScale: Float,
    val maxStepDt: Float,
    val jsonFiles: List<String>,
    val glowDurationSec: Float,
    val glowGapSec: Float,
    val glowStrength: Float,
)

internal interface ModularRigDriver {
    fun step(
        dt: Float,
        windScale: Float,
        stageProgress: Float,
    )

    fun onTap(
        cx: Float,
        cy: Float,
        stageProgress: Float,
    )

    fun onDrag(
        cx: Float,
        cy: Float,
        dragX: Float,
        stageProgress: Float,
    )

    fun render(
        canvas: android.graphics.Canvas,
        pack: RigSpritePack,
        stageProgress: Float,
        windScale: Float,
    )
}

private fun parseRigManifest(raw: String): ModularRigManifest? =
    runCatching {
        val obj = JSONObject(raw)
        val jsonArr = obj.optJSONArray("jsonFiles")
        val jsonFiles =
            if (jsonArr != null) {
                List(jsonArr.length()) { i -> jsonArr.getString(i) }
            } else {
                emptyList()
            }
        ModularRigManifest(
            rigFormat = obj.getString("rigFormat"),
            canvasSize = obj.optFloat("canvasSize", 900f),
            timeScale = obj.optFloat("timeScale", 0.5f),
            maxStepDt = obj.optFloat("maxStepDt", 0.045f),
            jsonFiles = jsonFiles,
            glowDurationSec = obj.optFloat("glowDurationSec", 3.0f),
            glowGapSec = obj.optFloat("glowGapSec", 2.0f),
            glowStrength = obj.optFloat("glowStrength", 0.52f),
        )
    }.getOrNull()

private fun createRigDriver(
    manifest: ModularRigManifest,
    pack: RigSpritePack,
): ModularRigDriver? =
    when (manifest.rigFormat) {
        "ink_stalk_rig" -> createInkStalkRigDriver(pack)
        "tidal_sanctuary_rig" -> createTidalSanctuaryRigDriver(pack)
        "solar_crucible_rig" -> createSolarCrucibleRigDriver(pack, manifest)
        else -> null
    }

private val rigManifestCache = LruCache<String, ModularRigManifest>(16)

/**
 * Unified Type 2 modular sprite-rig renderer.
 * Every Type 2 plant (loaded via its `SpeciesLifecycleProfile.rigAssetDir`) renders through this
 * single Composable, reading its format, timing, and effect parameters from `rig_manifest.json`.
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
    val context = LocalContext.current
    val activeManifest =
        remember(assetDir) {
            rigManifestCache.get(assetDir)
                ?: runCatching {
                    context.assets
                        .open("plant_rigs/$assetDir/rig_manifest.json")
                        .bufferedReader()
                        .use { it.readText() }
                }.getOrNull()?.let(::parseRigManifest)?.also { rigManifestCache.put(assetDir, it) }
        }
    if (activeManifest == null) {
        placeholder()
        return
    }
    val pack = rememberRigSpritePack(assetDir, activeManifest.jsonFiles)
    val driver = remember(pack, activeManifest) { pack?.let { createRigDriver(activeManifest, it) } }
    if (pack == null || driver == null) {
        placeholder()
        return
    }

    var frameNanos by remember(driver) { mutableLongStateOf(0L) }
    var lastNanos by remember(driver) { mutableLongStateOf(0L) }

    LaunchedEffect(driver, activeManifest) {
        while (true) {
            withFrameNanos { now ->
                val rawDt =
                    if (lastNanos == 0L) {
                        0.016f
                    } else {
                        ((now - lastNanos) / 1_000_000_000f).coerceIn(0.001f, activeManifest.maxStepDt)
                    }
                lastNanos = now
                driver.step(rawDt * activeManifest.timeScale, windScale, stageProgress)
                frameNanos = now
            }
        }
    }

    val canvasDim = activeManifest.canvasSize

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
            driver.render(c, pack, stageProgress, windScale)
            c.restore()
        }
    }
}
