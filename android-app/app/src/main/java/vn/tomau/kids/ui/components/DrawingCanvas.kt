package vn.tomau.kids.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import vn.tomau.kids.data.BrushType
import vn.tomau.kids.data.ColoringPage
import vn.tomau.kids.data.StickerType
import java.io.ByteArrayOutputStream
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

private sealed class HistoryEntry {
    data class FillPng(val beforePng: ByteArray, val afterPng: ByteArray) : HistoryEntry()
    data class OverlayPng(val beforePng: ByteArray, val afterPng: ByteArray) : HistoryEntry()
    data class ClearAll(val beforeFillPng: ByteArray, val beforeOverlayPng: ByteArray) : HistoryEntry()
}

@Stable
class ColoringCanvasController(
    val page: ColoringPage,
    initialFill: Bitmap? = null,
    initialOverlay: Bitmap? = null
) {
    companion object {
        const val CANVAS_SIZE = 800
    }

    var lineBitmap: Bitmap? = null
        private set
    private var regionMap: IntArray? = null

    val fillBitmap: Bitmap = Bitmap.createBitmap(CANVAS_SIZE, CANVAS_SIZE, Bitmap.Config.ARGB_8888).also { target ->
        target.eraseColor(AndroidColor.WHITE)
        if (initialFill != null && !initialFill.isRecycled) {
            AndroidCanvas(target).drawBitmap(
                initialFill,
                Rect(0, 0, initialFill.width, initialFill.height),
                Rect(0, 0, CANVAS_SIZE, CANVAS_SIZE),
                null
            )
        }
    }

    val overlayBitmap: Bitmap = Bitmap.createBitmap(CANVAS_SIZE, CANVAS_SIZE, Bitmap.Config.ARGB_8888).also { target ->
        if (initialOverlay != null && !initialOverlay.isRecycled) {
            AndroidCanvas(target).drawBitmap(
                initialOverlay,
                Rect(0, 0, initialOverlay.width, initialOverlay.height),
                Rect(0, 0, CANVAS_SIZE, CANVAS_SIZE),
                null
            )
        }
    }

    private val overlayCanvas = AndroidCanvas(overlayBitmap)
    private val strokeTempBitmap = Bitmap.createBitmap(CANVAS_SIZE, CANVAS_SIZE, Bitmap.Config.ARGB_8888)
    private val strokeTempCanvas = AndroidCanvas(strokeTempBitmap)
    private var activeClipMaskBitmap: Bitmap? = null
    private var cachedClipRegionId: Int = -1
    private var isActiveStrokeClipped: Boolean = false
    private var isStroking: Boolean = false

    private var strokeBeforePng: ByteArray? = null
    private var lastX: Float = 0f
    private var lastY: Float = 0f

    private val undoStack = ArrayDeque<HistoryEntry>()
    private val redoStack = ArrayDeque<HistoryEntry>()

    var redrawTick by mutableIntStateOf(0)
        private set
    var canUndo by mutableStateOf(false)
        private set
    var canRedo by mutableStateOf(false)
        private set
    var isDirty by mutableStateOf(false)

    suspend fun prepareLineArt(context: Context) {
        if (page.lineResId == 0 || lineBitmap != null) return
        val (bmp, regions) = withContext(Dispatchers.Default) {
            val raw = BitmapFactory.decodeResource(context.resources, page.lineResId)
            val sized = if (raw.width == CANVAS_SIZE && raw.height == CANVAS_SIZE) {
                raw
            } else {
                Bitmap.createScaledBitmap(raw, CANVAS_SIZE, CANVAS_SIZE, true).also { raw.recycle() }
            }
            val pixels = IntArray(CANVAS_SIZE * CANVAS_SIZE)
            sized.getPixels(pixels, 0, CANVAS_SIZE, 0, 0, CANVAS_SIZE, CANVAS_SIZE)
            val map = buildRegionMap(pixels, CANVAS_SIZE, CANVAS_SIZE)
            sized to map
        }
        lineBitmap = bmp
        regionMap = regions
        redrawTick++
    }

    private fun buildRegionMap(pixels: IntArray, w: Int, h: Int): IntArray {
        val n = w * h
        val map = IntArray(n)
        val wall = BooleanArray(n) { i -> ((pixels[i] ushr 24) and 0xFF) >= 105 }
        val queue = IntArray(n)
        var nextId = 0

        for (start in 0 until n) {
            if (wall[start] || map[start] != 0) continue
            nextId++
            var head = 0
            var tail = 0
            queue[tail++] = start
            map[start] = nextId
            while (head < tail) {
                val curr = queue[head++]
                val x = curr % w
                val y = curr / w
                if (x > 0) {
                    val left = curr - 1
                    if (!wall[left] && map[left] == 0) {
                        map[left] = nextId
                        queue[tail++] = left
                    }
                }
                if (x + 1 < w) {
                    val right = curr + 1
                    if (!wall[right] && map[right] == 0) {
                        map[right] = nextId
                        queue[tail++] = right
                    }
                }
                if (y > 0) {
                    val up = curr - w
                    if (!wall[up] && map[up] == 0) {
                        map[up] = nextId
                        queue[tail++] = up
                    }
                }
                if (y + 1 < h) {
                    val down = curr + w
                    if (!wall[down] && map[down] == 0) {
                        map[down] = nextId
                        queue[tail++] = down
                    }
                }
            }
        }
        return map
    }

    private fun lookupRegionId(x: Float, y: Float): Int {
        val map = regionMap ?: return 0
        val cx = x.toInt().coerceIn(0, CANVAS_SIZE - 1)
        val cy = y.toInt().coerceIn(0, CANVAS_SIZE - 1)
        val direct = map[cy * CANVAS_SIZE + cx]
        if (direct > 0) return direct

        // Small tolerance radius for toddler fingers tapping slightly on an outline
        for (r in 1..4) {
            for (dy in -r..r) {
                for (dx in -r..r) {
                    val nx = cx + dx
                    val ny = cy + dy
                    if (nx in 0 until CANVAS_SIZE && ny in 0 until CANVAS_SIZE) {
                        val candidate = map[ny * CANVAS_SIZE + nx]
                        if (candidate > 0) return candidate
                    }
                }
            }
        }
        return 0
    }

    private fun syncUndoFlags() {
        canUndo = undoStack.isNotEmpty()
        canRedo = redoStack.isNotEmpty()
    }

    private fun compressBitmap(bmp: Bitmap): ByteArray {
        val out = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.PNG, 85, out)
        return out.toByteArray()
    }

    private fun restoreBitmap(target: Bitmap, bytes: ByteArray) {
        val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return
        target.eraseColor(AndroidColor.TRANSPARENT)
        AndroidCanvas(target).drawBitmap(
            decoded,
            Rect(0, 0, decoded.width, decoded.height),
            Rect(0, 0, CANVAS_SIZE, CANVAS_SIZE),
            null
        )
        decoded.recycle()
    }

    private fun pushHistory(entry: HistoryEntry) {
        undoStack.addLast(entry)
        while (undoStack.size > 14) {
            undoStack.removeFirst()
        }
        redoStack.clear()
        isDirty = true
        syncUndoFlags()
    }

    fun fillAt(x: Float, y: Float, newColor: Color): Boolean {
        val map = regionMap ?: return false
        val targetId = lookupRegionId(x, y)
        if (targetId <= 0) return false

        val newArgb = newColor.toArgb()
        val w = CANVAS_SIZE
        val h = CANVAS_SIZE
        val pixels = IntArray(w * h)
        fillBitmap.getPixels(pixels, 0, w, 0, 0, w, h)

        val cx = x.toInt().coerceIn(0, w - 1)
        val cy = y.toInt().coerceIn(0, h - 1)
        if (pixels[cy * w + cx] == newArgb) return false

        val before = compressBitmap(fillBitmap)

        // Fill target region + 1-pixel anti-halo bleed into adjacent wall pixels (hidden cleanly under lineBitmap)
        for (i in pixels.indices) {
            if (map[i] == targetId) {
                pixels[i] = newArgb
            } else if (map[i] == 0) {
                val px = i % w
                val py = i / w
                val touchesTarget =
                    (px > 0 && map[i - 1] == targetId) ||
                    (px + 1 < w && map[i + 1] == targetId) ||
                    (py > 0 && map[i - w] == targetId) ||
                    (py + 1 < h && map[i + w] == targetId)
                if (touchesTarget) {
                    pixels[i] = newArgb
                }
            }
        }
        fillBitmap.setPixels(pixels, 0, w, 0, 0, w, h)
        val after = compressBitmap(fillBitmap)
        pushHistory(HistoryEntry.FillPng(before, after))
        redrawTick++
        return true
    }

    private fun ensureClipMaskForRegion(regionId: Int): Bitmap? {
        val map = regionMap ?: return null
        if (regionId <= 0) return null
        if (cachedClipRegionId == regionId && activeClipMaskBitmap != null) {
            return activeClipMaskBitmap
        }
        val mask = activeClipMaskBitmap
            ?: Bitmap.createBitmap(CANVAS_SIZE, CANVAS_SIZE, Bitmap.Config.ARGB_8888).also {
                activeClipMaskBitmap = it
            }
        val w = CANVAS_SIZE
        val pixels = IntArray(w * w)
        for (i in pixels.indices) {
            if (map[i] == regionId) {
                pixels[i] = AndroidColor.WHITE
            } else if (map[i] == 0) {
                val px = i % w
                val py = i / w
                val touches =
                    (px > 0 && map[i - 1] == regionId) ||
                    (px + 1 < w && map[i + 1] == regionId) ||
                    (py > 0 && map[i - w] == regionId) ||
                    (py + 1 < w && map[i + w] == regionId)
                if (touches) pixels[i] = AndroidColor.WHITE
            }
        }
        mask.setPixels(pixels, 0, w, 0, 0, w, w)
        cachedClipRegionId = regionId
        return mask
    }

    fun beginStroke(x: Float, y: Float, brush: BrushType, color: Color, size: Float, smartBumper: Boolean) {
        strokeBeforePng = compressBitmap(overlayBitmap)
        isStroking = true
        lastX = x
        lastY = y

        val useClip = smartBumper && !page.isFreeDraw && brush != BrushType.ERASER && regionMap != null
        isActiveStrokeClipped = if (useClip) {
            val rid = lookupRegionId(x, y)
            ensureClipMaskForRegion(rid) != null
        } else {
            false
        }

        if (isActiveStrokeClipped) {
            strokeTempBitmap.eraseColor(AndroidColor.TRANSPARENT)
            drawSegment(strokeTempCanvas, x, y, x + 0.5f, y + 0.5f, brush, color, size)
        } else {
            drawSegment(overlayCanvas, x, y, x + 0.5f, y + 0.5f, brush, color, size)
        }
        redrawTick++
    }

    fun moveStroke(x: Float, y: Float, brush: BrushType, color: Color, size: Float) {
        if (hypot((x - lastX).toDouble(), (y - lastY).toDouble()) < 1.4) return
        val targetCanvas = if (isActiveStrokeClipped) strokeTempCanvas else overlayCanvas
        drawSegment(targetCanvas, lastX, lastY, x, y, brush, color, size)
        lastX = x
        lastY = y
        redrawTick++
    }

    fun endStroke() {
        val before = strokeBeforePng ?: return
        if (isActiveStrokeClipped) {
            val mask = activeClipMaskBitmap
            if (mask != null) {
                val maskPaint = Paint().apply {
                    xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
                }
                strokeTempCanvas.drawBitmap(mask, 0f, 0f, maskPaint)
            }
            overlayCanvas.drawBitmap(strokeTempBitmap, 0f, 0f, null)
            strokeTempBitmap.eraseColor(AndroidColor.TRANSPARENT)
        }
        isStroking = false
        isActiveStrokeClipped = false
        val after = compressBitmap(overlayBitmap)
        pushHistory(HistoryEntry.OverlayPng(before, after))
        strokeBeforePng = null
        redrawTick++
    }

    fun drawActivePreviewLayer(native: AndroidCanvas) {
        if (!isStroking || !isActiveStrokeClipped) return
        val mask = activeClipMaskBitmap ?: return
        val layerId = native.saveLayer(0f, 0f, CANVAS_SIZE.toFloat(), CANVAS_SIZE.toFloat(), null)
        native.drawBitmap(strokeTempBitmap, 0f, 0f, null)
        val maskPaint = Paint().apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
        }
        native.drawBitmap(mask, 0f, 0f, maskPaint)
        native.restoreToCount(layerId)
    }

    fun stampSticker(type: StickerType, cx: Float, cy: Float, color: Color, size: Float) {
        val before = compressBitmap(overlayBitmap)
        val c = overlayCanvas
        c.save()
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            this.color = color.toArgb()
        }
        val outline = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = (size * 0.08f).coerceAtLeast(3f)
            strokeJoin = Paint.Join.ROUND
            strokeCap = Paint.Cap.ROUND
            this.color = AndroidColor.parseColor("#2C3E50")
        }
        when (type) {
            StickerType.STAR -> {
                val p = buildStar(cx, cy, size * 0.58f, size * 0.26f, 5)
                c.drawPath(p, paint); c.drawPath(p, outline)
            }
            StickerType.HEART -> {
                val r = size * 0.55f
                val p = AndroidPath().apply {
                    moveTo(cx, cy + r * 0.72f)
                    cubicTo(cx - r * 1.1f, cy + r * 0.05f, cx - r * 0.9f, cy - r * 0.85f, cx, cy - r * 0.25f)
                    cubicTo(cx + r * 0.9f, cy - r * 0.85f, cx + r * 1.1f, cy + r * 0.05f, cx, cy + r * 0.72f)
                    close()
                }
                c.drawPath(p, paint); c.drawPath(p, outline)
            }
            StickerType.FLOWER -> {
                val petalR = size * 0.26f
                val dist = size * 0.30f
                for (i in 0 until 6) {
                    val a = Math.toRadians(i * 60.0)
                    val px = cx + (dist * cos(a)).toFloat()
                    val py = cy + (dist * sin(a)).toFloat()
                    c.drawCircle(px, py, petalR, paint)
                    c.drawCircle(px, py, petalR, outline)
                }
                paint.color = AndroidColor.parseColor("#FFD426")
                c.drawCircle(cx, cy, size * 0.22f, paint)
                c.drawCircle(cx, cy, size * 0.22f, outline)
            }
            StickerType.SPARKLE -> {
                val p = buildStar(cx, cy, size * 0.62f, size * 0.14f, 4)
                c.drawPath(p, paint); c.drawPath(p, outline)
            }
            StickerType.SMILE -> {
                c.drawCircle(cx, cy, size * 0.52f, paint)
                c.drawCircle(cx, cy, size * 0.52f, outline)
                val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = AndroidColor.parseColor("#2C3E50") }
                c.drawCircle(cx - size * 0.18f, cy - size * 0.12f, size * 0.07f, dot)
                c.drawCircle(cx + size * 0.18f, cy - size * 0.12f, size * 0.07f, dot)
                val arc = RectF(cx - size * 0.25f, cy - size * 0.15f, cx + size * 0.25f, cy + size * 0.28f)
                c.drawArc(arc, 15f, 150f, false, outline)
            }
            StickerType.SUN -> {
                val ray = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = (size * 0.1f).coerceAtLeast(4f)
                    strokeCap = Paint.Cap.ROUND
                    this.color = color.toArgb()
                }
                for (i in 0 until 8) {
                    val a = Math.toRadians(i * 45.0)
                    c.drawLine(
                        cx + (size * 0.4f * cos(a)).toFloat(),
                        cy + (size * 0.4f * sin(a)).toFloat(),
                        cx + (size * 0.66f * cos(a)).toFloat(),
                        cy + (size * 0.66f * sin(a)).toFloat(),
                        ray
                    )
                }
                c.drawCircle(cx, cy, size * 0.34f, paint)
                c.drawCircle(cx, cy, size * 0.34f, outline)
            }
            StickerType.DROP -> {
                val r = size * 0.48f
                val p = AndroidPath().apply {
                    moveTo(cx, cy - r * 1.15f)
                    cubicTo(cx + r * 0.9f, cy - r * 0.1f, cx + r * 0.85f, cy + r * 0.95f, cx, cy + r * 0.95f)
                    cubicTo(cx - r * 0.85f, cy + r * 0.95f, cx - r * 0.9f, cy - r * 0.1f, cx, cy - r * 1.15f)
                    close()
                }
                c.drawPath(p, paint); c.drawPath(p, outline)
            }
            StickerType.LEAF -> {
                val r = size * 0.56f
                val p = AndroidPath().apply {
                    moveTo(cx - r * 0.85f, cy + r * 0.65f)
                    cubicTo(cx - r * 0.7f, cy - r * 0.75f, cx + r * 0.5f, cy - r * 0.85f, cx + r * 0.85f, cy - r * 0.65f)
                    cubicTo(cx + r * 0.7f, cy + r * 0.75f, cx - r * 0.45f, cy + r * 0.85f, cx - r * 0.85f, cy + r * 0.65f)
                    close()
                }
                c.drawPath(p, paint); c.drawPath(p, outline)
                c.drawLine(cx - r * 0.6f, cy + r * 0.45f, cx + r * 0.55f, cy - r * 0.45f, outline)
            }
        }
        c.restore()
        pushHistory(HistoryEntry.OverlayPng(before, compressBitmap(overlayBitmap)))
        redrawTick++
    }

    private fun buildStar(cx: Float, cy: Float, outerR: Float, innerR: Float, points: Int): AndroidPath {
        val p = AndroidPath()
        val total = points * 2
        for (i in 0 until total) {
            val a = Math.toRadians(-90.0 + i * (360.0 / total))
            val r = if (i % 2 == 0) outerR else innerR
            val x = cx + (r * cos(a)).toFloat()
            val y = cy + (r * sin(a)).toFloat()
            if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
        }
        p.close()
        return p
    }

    private fun drawSegment(
        c: AndroidCanvas,
        x1: Float,
        y1: Float,
        x2: Float,
        y2: Float,
        brush: BrushType,
        color: Color,
        size: Float
    ) {
        val scaledSize = size * 0.8f
        val argb = color.toArgb()
        when (brush) {
            BrushType.MARKER, BrushType.FILL_BUCKET -> {
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeCap = Paint.Cap.ROUND
                    strokeJoin = Paint.Join.ROUND
                    strokeWidth = scaledSize
                    this.color = argb
                }
                c.drawLine(x1, y1, x2, y2, p)
            }

            BrushType.CRAYON -> {
                val base = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeCap = Paint.Cap.ROUND
                    strokeWidth = scaledSize * 0.92f
                    this.color = Color(color.red, color.green, color.blue, 0.58f).toArgb()
                }
                c.drawLine(x1, y1, x2, y2, base)

                val grain = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                    this.color = Color(color.red, color.green, color.blue, 0.44f).toArgb()
                }
                val dist = hypot((x2 - x1).toDouble(), (y2 - y1).toDouble()).toFloat()
                val steps = (dist / 3.5f).toInt().coerceIn(1, 22)
                val rng = Random((x1 * 13 + y2 * 31).toInt())
                for (s in 0..steps) {
                    val t = s.toFloat() / steps
                    val bx = x1 + (x2 - x1) * t
                    val by = y1 + (y2 - y1) * t
                    repeat(6) {
                        val dx = (rng.nextFloat() - 0.5f) * scaledSize
                        val dy = (rng.nextFloat() - 0.5f) * scaledSize
                        val dotR = rng.nextFloat() * (scaledSize * 0.14f) + 1.2f
                        c.drawCircle(bx + dx, by + dy, dotR, grain)
                    }
                }
            }

            BrushType.WATERCOLOR -> {
                val outer = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeCap = Paint.Cap.ROUND
                    strokeWidth = scaledSize * 1.45f
                    this.color = Color(color.red, color.green, color.blue, 0.15f).toArgb()
                }
                val inner = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeCap = Paint.Cap.ROUND
                    strokeWidth = scaledSize * 0.85f
                    this.color = Color(color.red, color.green, color.blue, 0.23f).toArgb()
                }
                c.drawLine(x1, y1, x2, y2, outer)
                c.drawLine(x1, y1, x2, y2, inner)
            }

            BrushType.GLOW -> {
                val halo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeCap = Paint.Cap.ROUND
                    strokeWidth = scaledSize * 1.85f
                    this.color = Color(color.red, color.green, color.blue, 0.24f).toArgb()
                }
                val mid = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeCap = Paint.Cap.ROUND
                    strokeWidth = scaledSize * 1.15f
                    this.color = Color(color.red, color.green, color.blue, 0.58f).toArgb()
                }
                val core = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeCap = Paint.Cap.ROUND
                    strokeWidth = scaledSize * 0.42f
                    this.color = AndroidColor.WHITE
                }
                c.drawLine(x1, y1, x2, y2, halo)
                c.drawLine(x1, y1, x2, y2, mid)
                c.drawLine(x1, y1, x2, y2, core)
            }

            BrushType.ERASER -> {
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeCap = Paint.Cap.ROUND
                    strokeJoin = Paint.Join.ROUND
                    strokeWidth = scaledSize * 1.35f
                    xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
                }
                c.drawLine(x1, y1, x2, y2, p)
            }

            BrushType.STICKER -> Unit
        }
    }

    fun undo(): Boolean {
        val entry = undoStack.removeLastOrNull() ?: return false
        redoStack.addLast(entry)
        when (entry) {
            is HistoryEntry.FillPng -> restoreBitmap(fillBitmap, entry.beforePng)
            is HistoryEntry.OverlayPng -> restoreBitmap(overlayBitmap, entry.beforePng)
            is HistoryEntry.ClearAll -> {
                restoreBitmap(fillBitmap, entry.beforeFillPng)
                restoreBitmap(overlayBitmap, entry.beforeOverlayPng)
            }
        }
        syncUndoFlags()
        redrawTick++
        return true
    }

    fun redo(): Boolean {
        val entry = redoStack.removeLastOrNull() ?: return false
        undoStack.addLast(entry)
        when (entry) {
            is HistoryEntry.FillPng -> restoreBitmap(fillBitmap, entry.afterPng)
            is HistoryEntry.OverlayPng -> restoreBitmap(overlayBitmap, entry.afterPng)
            is HistoryEntry.ClearAll -> {
                fillBitmap.eraseColor(AndroidColor.WHITE)
                overlayBitmap.eraseColor(AndroidColor.TRANSPARENT)
            }
        }
        syncUndoFlags()
        redrawTick++
        return true
    }

    fun clearAll() {
        pushHistory(HistoryEntry.ClearAll(compressBitmap(fillBitmap), compressBitmap(overlayBitmap)))
        fillBitmap.eraseColor(AndroidColor.WHITE)
        overlayBitmap.eraseColor(AndroidColor.TRANSPARENT)
        redrawTick++
    }
}

@Composable
fun DrawingCanvas(
    controller: ColoringCanvasController,
    brush: BrushType,
    selectedColor: Color,
    brushSize: Float,
    selectedSticker: StickerType,
    smartBumper: Boolean,
    onFillFeedback: () -> Unit,
    onStrokeSound: () -> Unit,
    onStickerFeedback: (StickerType) -> Unit,
    onDrawingActiveChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    val rippleProgress = remember { Animatable(1f) }
    var rippleCenter by remember { mutableStateOf(Offset.Zero) }
    var rippleColor by remember { mutableStateOf(Color.Transparent) }

    LaunchedEffect(controller.page.id) {
        controller.prepareLineArt(context)
    }

    val tick = controller.redrawTick
    val sizeF = ColoringCanvasController.CANVAS_SIZE.toFloat()

    Box(modifier = modifier.background(Color.White)) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(brush, selectedColor, brushSize, selectedSticker, smartBumper, controller) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val side = minOf(size.width, size.height).toFloat().coerceAtLeast(1f)
                        val offsetX = (size.width - side) / 2f
                        val offsetY = (size.height - side) / 2f

                        fun toCanvas(pos: Offset): Offset = Offset(
                            ((pos.x - offsetX) / side * sizeF).coerceIn(0f, sizeF - 1f),
                            ((pos.y - offsetY) / side * sizeF).coerceIn(0f, sizeF - 1f)
                        )

                        val start = toCanvas(down.position)
                        when {
                            brush == BrushType.FILL_BUCKET && !controller.page.isFreeDraw -> {
                                val changed = controller.fillAt(start.x, start.y, selectedColor)
                                rippleCenter = start
                                rippleColor = selectedColor
                                scope.launch {
                                    rippleProgress.snapTo(0f)
                                    rippleProgress.animateTo(1f, tween(360))
                                }
                                if (changed) onFillFeedback()
                                down.consume()
                            }

                            brush == BrushType.STICKER -> {
                                controller.stampSticker(
                                    selectedSticker,
                                    start.x,
                                    start.y,
                                    selectedColor,
                                    size = (brushSize * 2.2f).coerceIn(48f, 118f)
                                )
                                onStickerFeedback(selectedSticker)
                                down.consume()
                            }

                            else -> {
                                onDrawingActiveChanged(true)
                                controller.beginStroke(
                                    start.x, start.y,
                                    if (brush == BrushType.FILL_BUCKET) BrushType.MARKER else brush,
                                    selectedColor, brushSize, smartBumper
                                )
                                onStrokeSound()
                                down.consume()

                                val pointerId = down.id
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                                    if (!change.pressed) {
                                        change.consume()
                                        break
                                    }
                                    if (change.positionChanged()) {
                                        val pt = toCanvas(change.position)
                                        controller.moveStroke(
                                            pt.x, pt.y,
                                            if (brush == BrushType.FILL_BUCKET) BrushType.MARKER else brush,
                                            selectedColor, brushSize
                                        )
                                        change.consume()
                                    }
                                }
                                controller.endStroke()
                                onDrawingActiveChanged(false)
                            }
                        }
                    }
                }
        ) {
            @Suppress("UNUSED_VARIABLE")
            val redrawToken = tick

            val side = minOf(size.width, size.height)
            val offsetX = (size.width - side) / 2f
            val offsetY = (size.height - side) / 2f
            val scale = side / sizeF

            drawIntoCanvas { canvas ->
                val native = canvas.nativeCanvas
                native.save()
                native.translate(offsetX, offsetY)
                native.scale(scale, scale)

                // Layer 1: Flood-filled base bitmap
                native.drawBitmap(controller.fillBitmap, 0f, 0f, null)

                // Layer 2: Permanent freehand brush / sticker overlay
                native.drawBitmap(controller.overlayBitmap, 0f, 0f, null)

                // Layer 2b: Active stroke clipped live by Smart Bumper
                controller.drawActivePreviewLayer(native)

                // Layer 3: Crisp storybook line-art overlay on top
                controller.lineBitmap?.let { native.drawBitmap(it, 0f, 0f, null) }

                // Joyful tap ripple on fill
                if (rippleProgress.value < 0.99f) {
                    val p = rippleProgress.value
                    val rPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.STROKE
                        strokeWidth = 9f * (1f - p) + 2f
                        color = Color(
                            rippleColor.red,
                            rippleColor.green,
                            rippleColor.blue,
                            (1f - p) * 0.75f
                        ).toArgb()
                    }
                    native.drawCircle(rippleCenter.x, rippleCenter.y, 16f + p * 95f, rPaint)
                }

                native.restore()
            }
        }
    }
}
