package com.mamxanh.app.core.components.design.rigs

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

internal data class RigSpritePack(
    val bitmaps: Map<String, Bitmap>,
    val jsonFiles: Map<String, String>,
)

private val rigPackCache = LruCache<String, RigSpritePack>(12)

@Composable
internal fun rememberRigSpritePack(
    species: String,
    jsonNames: List<String>,
): RigSpritePack? {
    val context = LocalContext.current
    val inspection = LocalInspectionMode.current
    return if (inspection) {
        loadRigSpritePack(context, species, jsonNames)
    } else {
        produceState<RigSpritePack?>(initialValue = rigPackCache.get(species), species) {
            val cached = rigPackCache.get(species)
            if (cached != null) {
                value = cached
            } else {
                val loaded = withContext(Dispatchers.IO) { loadRigSpritePack(context, species, jsonNames) }
                if (loaded != null) rigPackCache.put(species, loaded)
                value = loaded
            }
        }.value
    }
}

private fun loadRigSpritePack(
    context: Context,
    species: String,
    jsonNames: List<String>,
): RigSpritePack? =
    runCatching {
        val assetManager = context.assets
        val spritesDir = "plant_rigs/$species/sprites"
        val files = assetManager.list(spritesDir).orEmpty()
        val bitmaps = HashMap<String, Bitmap>(files.size)
        for (file in files) {
            val key = file.substringBeforeLast('.')
            assetManager.open("$spritesDir/$file").use { stream ->
                BitmapFactory.decodeStream(stream)?.let { bmp -> bitmaps[key] = bmp }
            }
        }
        val jsons = HashMap<String, String>(jsonNames.size)
        for (name in jsonNames) {
            assetManager.open("plant_rigs/$species/$name").bufferedReader().use { reader ->
                jsons[name] = reader.readText()
            }
        }
        RigSpritePack(bitmaps = bitmaps, jsonFiles = jsons)
    }.getOrNull()

internal fun JSONObject.optFloat(
    key: String,
    fallback: Float = 0f,
): Float = if (has(key) && !isNull(key)) optDouble(key, fallback.toDouble()).toFloat() else fallback

internal fun JSONArray.forEachObject(block: (Int, JSONObject) -> Unit) {
    for (i in 0 until length()) {
        block(i, getJSONObject(i))
    }
}

internal fun smoothstep01(t: Float): Float {
    val c = t.coerceIn(0f, 1f)
    return c * c * (3f - 2f * c)
}

internal fun lerpF(
    a: Float,
    b: Float,
    t: Float,
): Float = a + (b - a) * t

internal fun Paint.setAlphaUnit(alpha: Float) {
    this.alpha = (alpha.coerceIn(0f, 1f) * 255f).toInt()
}

internal fun drawBitmapPart(
    canvas: android.graphics.Canvas,
    bmp: Bitmap,
    sx: Int,
    sy: Int,
    sw: Int,
    sh: Int,
    dx: Float,
    dy: Float,
    dw: Float,
    dh: Float,
    paint: Paint,
    srcRect: Rect,
    dstRect: RectF,
) {
    if (sw <= 0 || sh <= 0 || dw <= 0f || dh <= 0f) return
    srcRect.set(sx, sy, sx + sw, sy + sh)
    dstRect.set(dx, dy, dx + dw, dy + dh)
    canvas.drawBitmap(bmp, srcRect, dstRect, paint)
}
