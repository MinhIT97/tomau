package vn.tomau.kids.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import vn.tomau.kids.data.ArtworkFrame
import vn.tomau.kids.data.ArtworkStorage
import vn.tomau.kids.data.BrushType
import vn.tomau.kids.data.ColoringPage
import vn.tomau.kids.data.RegionAnalyzer
import vn.tomau.kids.data.RegionInfo
import vn.tomau.kids.data.StickerType
import vn.tomau.kids.data.StudioPlayMode
import vn.tomau.kids.data.TracingGuide
import java.io.ByteArrayOutputStream
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

private sealed class HistoryEntry {
    data class FillPng(val beforePng: Deferred<ByteArray>, val afterPng: Deferred<ByteArray>) : HistoryEntry()
    data class OverlayPng(val beforePng: Deferred<ByteArray>, val afterPng: Deferred<ByteArray>) : HistoryEntry()
    data class DualPng(
        val beforeFillPng: Deferred<ByteArray>,
        val afterFillPng: Deferred<ByteArray>,
        val beforeOverlayPng: Deferred<ByteArray>,
        val afterOverlayPng: Deferred<ByteArray>
    ) : HistoryEntry()
    data class ClearAll(val beforeFillPng: Deferred<ByteArray>, val beforeOverlayPng: Deferred<ByteArray>) : HistoryEntry()
}

@Stable
class ColoringCanvasController(
    val page: ColoringPage,
    initialFill: Bitmap? = null,
    initialOverlay: Bitmap? = null
) {
    companion object {
        const val CANVAS_SIZE = 800
        const val MIN_ZOOM = 1f
        const val MAX_ZOOM = 4.5f
    }

    var lineBitmap: Bitmap? = null
        private set
    private var regionMap: IntArray? = null
    private var regionMeta: List<RegionInfo> = emptyList()
    var interiorRegions by mutableStateOf<List<RegionInfo>>(emptyList())
        private set
    var progressPercent by mutableIntStateOf(0)
        private set
    var starsEarned by mutableIntStateOf(0)
        private set
    var coloredRegionIds by mutableStateOf<Set<Int>>(emptySet())
        private set
    var colorByNumberMap by mutableStateOf<Map<Int, Int>>(emptyMap())
        private set
    private var numberSlotCount: Int = 6
    private var numberMinPixels: Int = 260
    private var progressJob: Job? = null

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

    private val fillCanvas = AndroidCanvas(fillBitmap)
    private val overlayCanvas = AndroidCanvas(overlayBitmap)
    private val strokeTempBitmap = Bitmap.createBitmap(CANVAS_SIZE, CANVAS_SIZE, Bitmap.Config.ARGB_8888)
    private val strokeTempCanvas = AndroidCanvas(strokeTempBitmap)
    private var activeClipMaskBitmap: Bitmap? = null
    private var cachedClipRegionId: Int = -1
    private var questHighlightMaskBitmap: Bitmap? = null
    private var cachedQuestRegionId: Int = -1
    private var isActiveStrokeClipped: Boolean = false
    private var isStroking: Boolean = false
    private var isErasingStroke: Boolean = false

    private val historyScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var strokeBeforeOverlayPng: Deferred<ByteArray>? = null
    private var strokeBeforeFillPng: Deferred<ByteArray>? = null
    private var lastX: Float = 0f
    private var lastY: Float = 0f
    private var rainbowHue: Float = 0f

    // Reusable Paints to eliminate per-move GC churn during smooth drawing
    private val dstInPaint = Paint().apply {
        xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
    }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val eraserOverlayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
    }
    private val eraserFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        color = AndroidColor.WHITE
    }
    val lineDrawPaint = Paint(Paint.FILTER_BITMAP_FLAG)

    private val undoStack = ArrayDeque<HistoryEntry>()
    private val redoStack = ArrayDeque<HistoryEntry>()

    var redrawTick by mutableIntStateOf(0)
        private set
    var canUndo by mutableStateOf(false)
        private set
    var canRedo by mutableStateOf(false)
        private set
    var isDirty by mutableStateOf(false)
    var isRestoring by mutableStateOf(false)
        private set
    var isDisposed by mutableStateOf(false)
        private set

    var zoomScale by mutableFloatStateOf(1f)
        private set
    var panX by mutableFloatStateOf(0f)
        private set
    var panY by mutableFloatStateOf(0f)
        private set
    var isPanMode by mutableStateOf(false)
    private var viewportSidePx: Float = 1f

    fun updateViewportBounds(width: Float, height: Float) {
        viewportSidePx = minOf(width, height).coerceAtLeast(1f)
        clampPan()
    }

    private fun clampPan() {
        if (zoomScale <= 1.02f) {
            zoomScale = 1f
            panX = 0f
            panY = 0f
            isPanMode = false
            return
        }
        val maxPan = viewportSidePx * (zoomScale - 1f) / 2f
        panX = panX.coerceIn(-maxPan, maxPan)
        panY = panY.coerceIn(-maxPan, maxPan)
    }

    fun zoomBy(factor: Float) {
        val oldZoom = zoomScale
        val newZoom = (oldZoom * factor).coerceIn(MIN_ZOOM, MAX_ZOOM)
        val ratio = newZoom / oldZoom
        zoomScale = newZoom
        panX *= ratio
        panY *= ratio
        clampPan()
    }

    fun resetZoom() {
        zoomScale = 1f
        panX = 0f
        panY = 0f
        isPanMode = false
    }

    fun applyPinchTransform(
        prevCentroid: Offset,
        currCentroid: Offset,
        zoomFactor: Float,
        viewWidth: Float,
        viewHeight: Float
    ) {
        val cx = viewWidth / 2f
        val cy = viewHeight / 2f
        val oldZoom = zoomScale
        val newZoom = (oldZoom * zoomFactor).coerceIn(MIN_ZOOM, MAX_ZOOM)
        val ratio = newZoom / oldZoom
        panX = currCentroid.x - cx - (prevCentroid.x - cx - panX) * ratio
        panY = currCentroid.y - cy - (prevCentroid.y - cy - panY) * ratio
        zoomScale = newZoom
        updateViewportBounds(viewWidth, viewHeight)
    }

    fun applyPanDelta(dx: Float, dy: Float, viewWidth: Float, viewHeight: Float) {
        panX += dx
        panY += dy
        updateViewportBounds(viewWidth, viewHeight)
    }

    fun screenToCanvas(pos: Offset, viewWidth: Float, viewHeight: Float): Offset {
        val side = minOf(viewWidth, viewHeight).coerceAtLeast(1f)
        val cx = viewWidth / 2f
        val cy = viewHeight / 2f
        val baseOffsetX = (viewWidth - side) / 2f
        val baseOffsetY = (viewHeight - side) / 2f
        val bx = cx + (pos.x - cx - panX) / zoomScale
        val by = cy + (pos.y - cy - panY) / zoomScale
        val sizeF = CANVAS_SIZE.toFloat()
        return Offset(
            ((bx - baseOffsetX) / side * sizeF).coerceIn(0f, sizeF - 1f),
            ((by - baseOffsetY) / side * sizeF).coerceIn(0f, sizeF - 1f)
        )
    }

    fun configureNumberPuzzle(maxColors: Int, minPixels: Int) {
        if (numberSlotCount == maxColors && numberMinPixels == minPixels && colorByNumberMap.isNotEmpty()) {
            return
        }
        numberSlotCount = maxColors.coerceIn(2, 6)
        numberMinPixels = minPixels.coerceAtLeast(180)
        if (interiorRegions.isNotEmpty()) {
            colorByNumberMap = RegionAnalyzer.assignColorByNumberSlots(
                interior = interiorRegions,
                slotCount = numberSlotCount,
                preferredMinPixels = numberMinPixels
            )
            redrawTick++
        }
    }

    suspend fun prepareLineArt(context: Context) {
        if (page.lineResId == 0) {
            scheduleProgressEvaluation()
            return
        }
        if (lineBitmap != null) return
        val (bmp, regionData) = withContext(Dispatchers.Default) {
            val raw = BitmapFactory.decodeResource(context.resources, page.lineResId)
            val sized = if (raw.width == CANVAS_SIZE && raw.height == CANVAS_SIZE) {
                raw
            } else {
                Bitmap.createScaledBitmap(raw, CANVAS_SIZE, CANVAS_SIZE, true).also { raw.recycle() }
            }
            val pixels = IntArray(CANVAS_SIZE * CANVAS_SIZE)
            sized.getPixels(pixels, 0, CANVAS_SIZE, 0, 0, CANVAS_SIZE, CANVAS_SIZE)
            val (map, infos) = RegionAnalyzer.analyzeLineArt(pixels, CANVAS_SIZE, CANVAS_SIZE)
            Triple(sized, map, infos)
        }.let { it.first to (it.second to it.third) }
        lineBitmap = bmp
        regionMap = regionData.first
        regionMeta = regionData.second
        val inner = RegionAnalyzer.selectInteriorRegions(regionMeta)
        interiorRegions = inner
        colorByNumberMap = RegionAnalyzer.assignColorByNumberSlots(
            interior = inner,
            slotCount = numberSlotCount,
            preferredMinPixels = numberMinPixels
        )
        redrawTick++
        scheduleProgressEvaluation()
    }

    fun scheduleProgressEvaluation() {
        if (isDisposed || fillBitmap.isRecycled || overlayBitmap.isRecycled) return
        val n = CANVAS_SIZE * CANVAS_SIZE
        val fillCopy = IntArray(n)
        val overlayCopy = IntArray(n)
        fillBitmap.getPixels(fillCopy, 0, CANVAS_SIZE, 0, 0, CANVAS_SIZE, CANVAS_SIZE)
        overlayBitmap.getPixels(overlayCopy, 0, CANVAS_SIZE, 0, 0, CANVAS_SIZE, CANVAS_SIZE)
        val mapSnapshot = regionMap
        val innerSnapshot = interiorRegions
        val metaSize = regionMeta.size
        val isFreeDraw = page.isFreeDraw

        progressJob?.cancel()
        progressJob = historyScope.launch {
            val (pct, coloredIds) = RegionAnalyzer.evaluateProgress(
                fillPixels = fillCopy,
                overlayPixels = overlayCopy,
                regionMap = mapSnapshot,
                interior = innerSnapshot,
                totalRegionCount = metaSize,
                w = CANVAS_SIZE,
                h = CANVAS_SIZE,
                isFreeDraw = isFreeDraw
            )

            withContext(Dispatchers.Main) {
                if (!isDisposed) {
                    progressPercent = pct
                    starsEarned = when {
                        pct >= 85 -> 3
                        pct >= 55 -> 2
                        pct >= 25 -> 1
                        else -> 0
                    }
                    coloredRegionIds = coloredIds
                }
            }
        }
    }

    fun lookupRegionId(x: Float, y: Float): Int {
        val map = regionMap ?: return 0
        val cx = x.toInt().coerceIn(0, CANVAS_SIZE - 1)
        val cy = y.toInt().coerceIn(0, CANVAS_SIZE - 1)
        val direct = map[cy * CANVAS_SIZE + cx]
        if (direct > 0) return direct

        // Small tolerance radius for toddler fingers tapping slightly on an outline, scaled down when zoomed in
        val maxRadius = (4f / zoomScale).roundToInt().coerceIn(1, 4)
        for (r in 1..maxRadius) {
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

    private fun snapshotAsync(bmp: Bitmap): Deferred<ByteArray> {
        val copy = bmp.copy(Bitmap.Config.ARGB_8888, false)
        return historyScope.async {
            try {
                compressBitmap(copy)
            } finally {
                copy.recycle()
            }
        }
    }

    private suspend fun decodePng(bytes: ByteArray): Bitmap? = withContext(Dispatchers.Default) {
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    }

    private fun applyDecodedBitmap(target: Bitmap, decoded: Bitmap?) {
        if (decoded == null || isDisposed || target.isRecycled) {
            decoded?.recycle()
            return
        }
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
        if (isDisposed || isRestoring) return false
        val map = regionMap ?: return false
        val targetId = lookupRegionId(x, y)
        if (targetId <= 0) return false

        val newArgb = newColor.toArgb()
        val w = CANVAS_SIZE
        val h = CANVAS_SIZE
        val pixels = IntArray(w * h)
        fillBitmap.getPixels(pixels, 0, w, 0, 0, w, h)

        var hasChange = false
        for (i in pixels.indices) {
            if (map[i] == targetId && pixels[i] != newArgb) {
                hasChange = true
                break
            }
        }
        if (!hasChange) return false

        val before = snapshotAsync(fillBitmap)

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
        val after = snapshotAsync(fillBitmap)
        pushHistory(HistoryEntry.FillPng(before, after))
        redrawTick++
        scheduleProgressEvaluation()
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

    fun getRegionHighlightMask(regionId: Int): Bitmap? {
        if (isDisposed || regionId <= 0) return null
        val map = regionMap ?: return null
        if (cachedQuestRegionId == regionId && questHighlightMaskBitmap != null) {
            return questHighlightMaskBitmap
        }
        val mask = questHighlightMaskBitmap
            ?: Bitmap.createBitmap(CANVAS_SIZE, CANVAS_SIZE, Bitmap.Config.ARGB_8888).also {
                questHighlightMaskBitmap = it
            }
        val pixels = IntArray(CANVAS_SIZE * CANVAS_SIZE)
        for (i in pixels.indices) {
            if (map[i] == regionId) {
                pixels[i] = AndroidColor.WHITE
            }
        }
        mask.setPixels(pixels, 0, CANVAS_SIZE, 0, 0, CANVAS_SIZE, CANVAS_SIZE)
        cachedQuestRegionId = regionId
        return mask
    }

    fun beginStroke(x: Float, y: Float, brush: BrushType, color: Color, size: Float, smartBumper: Boolean) {
        if (isDisposed || isRestoring) return
        strokeBeforeOverlayPng = snapshotAsync(overlayBitmap)
        isErasingStroke = brush == BrushType.ERASER
        strokeBeforeFillPng = if (isErasingStroke) snapshotAsync(fillBitmap) else null
        isStroking = true
        lastX = x
        lastY = y

        val useClip = smartBumper && !page.isFreeDraw && !isErasingStroke && regionMap != null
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
        if (!isStroking || isDisposed) return
        if (hypot((x - lastX).toDouble(), (y - lastY).toDouble()) < 1.4) return
        val targetCanvas = if (isActiveStrokeClipped) strokeTempCanvas else overlayCanvas
        drawSegment(targetCanvas, lastX, lastY, x, y, brush, color, size)
        lastX = x
        lastY = y
        redrawTick++
    }

    fun endStroke() {
        val beforeOverlay = strokeBeforeOverlayPng ?: return
        if (isActiveStrokeClipped) {
            val mask = activeClipMaskBitmap
            if (mask != null) {
                strokeTempCanvas.drawBitmap(mask, 0f, 0f, dstInPaint)
            }
            overlayCanvas.drawBitmap(strokeTempBitmap, 0f, 0f, null)
            strokeTempBitmap.eraseColor(AndroidColor.TRANSPARENT)
        }
        isStroking = false
        isActiveStrokeClipped = false
        val afterOverlay = snapshotAsync(overlayBitmap)
        val beforeFill = strokeBeforeFillPng
        if (isErasingStroke && beforeFill != null) {
            pushHistory(
                HistoryEntry.DualPng(
                    beforeFillPng = beforeFill,
                    afterFillPng = snapshotAsync(fillBitmap),
                    beforeOverlayPng = beforeOverlay,
                    afterOverlayPng = afterOverlay
                )
            )
        } else {
            pushHistory(HistoryEntry.OverlayPng(beforeOverlay, afterOverlay))
        }
        isErasingStroke = false
        strokeBeforeOverlayPng = null
        strokeBeforeFillPng = null
        redrawTick++
        scheduleProgressEvaluation()
    }

    fun drawActivePreviewLayer(native: AndroidCanvas) {
        if (!isStroking || !isActiveStrokeClipped || isDisposed) return
        val mask = activeClipMaskBitmap ?: return
        val layerId = native.saveLayer(0f, 0f, CANVAS_SIZE.toFloat(), CANVAS_SIZE.toFloat(), null)
        native.drawBitmap(strokeTempBitmap, 0f, 0f, null)
        native.drawBitmap(mask, 0f, 0f, dstInPaint)
        native.restoreToCount(layerId)
    }

    fun stampSticker(type: StickerType, cx: Float, cy: Float, color: Color, size: Float) {
        if (isDisposed || isRestoring) return
        val before = snapshotAsync(overlayBitmap)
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
            StickerType.CROWN -> {
                val r = size * 0.56f
                val p = AndroidPath().apply {
                    moveTo(cx - r * 0.9f, cy + r * 0.55f)
                    lineTo(cx - r * 1.0f, cy - r * 0.45f)
                    lineTo(cx - r * 0.42f, cy + r * 0.05f)
                    lineTo(cx, cy - r * 0.72f)
                    lineTo(cx + r * 0.42f, cy + r * 0.05f)
                    lineTo(cx + r * 1.0f, cy - r * 0.45f)
                    lineTo(cx + r * 0.9f, cy + r * 0.55f)
                    close()
                }
                c.drawPath(p, paint); c.drawPath(p, outline)
                val jewel = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = AndroidColor.parseColor("#FFD426") }
                c.drawCircle(cx, cy + r * 0.15f, r * 0.16f, jewel)
            }
            StickerType.RAINBOW_ICON -> {
                val r = size * 0.62f
                val band = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeCap = Paint.Cap.ROUND
                    strokeWidth = r * 0.22f
                }
                band.color = AndroidColor.parseColor("#FF5A5F")
                c.drawArc(RectF(cx - r * 0.85f, cy - r * 0.5f, cx + r * 0.85f, cy + r * 1.1f), 180f, 180f, false, band)
                band.color = AndroidColor.parseColor("#FFE14D")
                c.drawArc(RectF(cx - r * 0.58f, cy - r * 0.23f, cx + r * 0.58f, cy + r * 0.83f), 180f, 180f, false, band)
                band.color = AndroidColor.parseColor("#4CC3FF")
                c.drawArc(RectF(cx - r * 0.32f, cy + r * 0.03f, cx + r * 0.32f, cy + r * 0.57f), 180f, 180f, false, band)
            }
            StickerType.PAW -> {
                val r = size * 0.48f
                c.drawOval(RectF(cx - r * 0.55f, cy - r * 0.1f, cx + r * 0.55f, cy + r * 0.72f), paint)
                c.drawOval(RectF(cx - r * 0.55f, cy - r * 0.1f, cx + r * 0.55f, cy + r * 0.72f), outline)
                val toes = listOf(-0.68f to -0.18f, -0.26f to -0.56f, 0.26f to -0.56f, 0.68f to -0.18f)
                toes.forEach { (tx, ty) ->
                    c.drawCircle(cx + r * tx, cy + r * ty, r * 0.24f, paint)
                    c.drawCircle(cx + r * tx, cy + r * ty, r * 0.24f, outline)
                }
            }
        }
        c.restore()
        pushHistory(HistoryEntry.OverlayPng(before, snapshotAsync(overlayBitmap)))
        redrawTick++
        scheduleProgressEvaluation()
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
                strokePaint.strokeWidth = scaledSize
                strokePaint.color = argb
                c.drawLine(x1, y1, x2, y2, strokePaint)
            }

            BrushType.CRAYON -> {
                strokePaint.strokeWidth = scaledSize * 0.92f
                strokePaint.color = Color(color.red, color.green, color.blue, 0.58f).toArgb()
                c.drawLine(x1, y1, x2, y2, strokePaint)

                fillPaint.color = Color(color.red, color.green, color.blue, 0.44f).toArgb()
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
                        c.drawCircle(bx + dx, by + dy, dotR, fillPaint)
                    }
                }
            }

            BrushType.WATERCOLOR -> {
                strokePaint.strokeWidth = scaledSize * 1.45f
                strokePaint.color = Color(color.red, color.green, color.blue, 0.15f).toArgb()
                c.drawLine(x1, y1, x2, y2, strokePaint)

                strokePaint.strokeWidth = scaledSize * 0.85f
                strokePaint.color = Color(color.red, color.green, color.blue, 0.23f).toArgb()
                c.drawLine(x1, y1, x2, y2, strokePaint)
            }

            BrushType.GLOW -> {
                strokePaint.strokeWidth = scaledSize * 1.85f
                strokePaint.color = Color(color.red, color.green, color.blue, 0.24f).toArgb()
                c.drawLine(x1, y1, x2, y2, strokePaint)

                strokePaint.strokeWidth = scaledSize * 1.15f
                strokePaint.color = Color(color.red, color.green, color.blue, 0.58f).toArgb()
                c.drawLine(x1, y1, x2, y2, strokePaint)

                strokePaint.strokeWidth = scaledSize * 0.42f
                strokePaint.color = AndroidColor.WHITE
                c.drawLine(x1, y1, x2, y2, strokePaint)
            }

            BrushType.RAINBOW -> {
                val dist = hypot((x2 - x1).toDouble(), (y2 - y1).toDouble()).toFloat()
                rainbowHue = (rainbowHue + dist * 0.7f + 2.5f) % 360f
                val hsv = floatArrayOf(rainbowHue, 0.88f, 0.98f)
                strokePaint.strokeWidth = scaledSize * 1.08f
                strokePaint.color = AndroidColor.HSVToColor(hsv)
                c.drawLine(x1, y1, x2, y2, strokePaint)
            }

            BrushType.GLITTER -> {
                strokePaint.strokeWidth = scaledSize * 0.82f
                strokePaint.color = Color(color.red, color.green, color.blue, 0.42f).toArgb()
                c.drawLine(x1, y1, x2, y2, strokePaint)

                val dist = hypot((x2 - x1).toDouble(), (y2 - y1).toDouble()).toFloat()
                val count = (dist / 8f).toInt().coerceIn(2, 14)
                val rng = Random(((x1 * 19 + y2 * 43).toInt()) xor rainbowHue.toInt())
                rainbowHue = (rainbowHue + 7f) % 360f
                for (i in 0 until count) {
                    val t = if (count <= 1) 0.5f else i.toFloat() / (count - 1)
                    val sx = x1 + (x2 - x1) * t + (rng.nextFloat() - 0.5f) * scaledSize * 1.65f
                    val sy = y1 + (y2 - y1) * t + (rng.nextFloat() - 0.5f) * scaledSize * 1.65f
                    val r = (rng.nextFloat() * scaledSize * 0.24f + 2.2f).coerceAtLeast(2.2f)
                    fillPaint.color = when (i % 3) {
                        0 -> AndroidColor.WHITE
                        1 -> AndroidColor.parseColor("#FFE14D")
                        else -> argb
                    }
                    val star = buildStar(sx, sy, r * 1.45f, r * 0.45f, 4)
                    c.drawPath(star, fillPaint)
                }
            }

            BrushType.ERASER -> {
                val width = scaledSize * 1.35f
                eraserOverlayPaint.strokeWidth = width
                c.drawLine(x1, y1, x2, y2, eraserOverlayPaint)
                eraserFillPaint.strokeWidth = width
                fillCanvas.drawLine(x1, y1, x2, y2, eraserFillPaint)
            }

            BrushType.STICKER -> Unit
        }
    }

    suspend fun undo(): Boolean {
        if (isDisposed || isRestoring || isStroking) return false
        val entry = undoStack.removeLastOrNull() ?: return false
        isRestoring = true
        try {
            redoStack.addLast(entry)
            when (entry) {
                is HistoryEntry.FillPng -> {
                    val bmp = decodePng(entry.beforePng.await())
                    applyDecodedBitmap(fillBitmap, bmp)
                }
                is HistoryEntry.OverlayPng -> {
                    val bmp = decodePng(entry.beforePng.await())
                    applyDecodedBitmap(overlayBitmap, bmp)
                }
                is HistoryEntry.DualPng -> {
                    val fBmp = decodePng(entry.beforeFillPng.await())
                    val oBmp = decodePng(entry.beforeOverlayPng.await())
                    applyDecodedBitmap(fillBitmap, fBmp)
                    applyDecodedBitmap(overlayBitmap, oBmp)
                }
                is HistoryEntry.ClearAll -> {
                    val fBmp = decodePng(entry.beforeFillPng.await())
                    val oBmp = decodePng(entry.beforeOverlayPng.await())
                    applyDecodedBitmap(fillBitmap, fBmp)
                    applyDecodedBitmap(overlayBitmap, oBmp)
                }
            }
            syncUndoFlags()
            redrawTick++
            scheduleProgressEvaluation()
            return true
        } finally {
            isRestoring = false
        }
    }

    suspend fun redo(): Boolean {
        if (isDisposed || isRestoring || isStroking) return false
        val entry = redoStack.removeLastOrNull() ?: return false
        isRestoring = true
        try {
            undoStack.addLast(entry)
            when (entry) {
                is HistoryEntry.FillPng -> {
                    val bmp = decodePng(entry.afterPng.await())
                    applyDecodedBitmap(fillBitmap, bmp)
                }
                is HistoryEntry.OverlayPng -> {
                    val bmp = decodePng(entry.afterPng.await())
                    applyDecodedBitmap(overlayBitmap, bmp)
                }
                is HistoryEntry.DualPng -> {
                    val fBmp = decodePng(entry.afterFillPng.await())
                    val oBmp = decodePng(entry.afterOverlayPng.await())
                    applyDecodedBitmap(fillBitmap, fBmp)
                    applyDecodedBitmap(overlayBitmap, oBmp)
                }
                is HistoryEntry.ClearAll -> {
                    if (!fillBitmap.isRecycled) fillBitmap.eraseColor(AndroidColor.WHITE)
                    if (!overlayBitmap.isRecycled) overlayBitmap.eraseColor(AndroidColor.TRANSPARENT)
                }
            }
            syncUndoFlags()
            redrawTick++
            scheduleProgressEvaluation()
            return true
        } finally {
            isRestoring = false
        }
    }

    fun clearAll() {
        if (isDisposed || isRestoring) return
        pushHistory(HistoryEntry.ClearAll(snapshotAsync(fillBitmap), snapshotAsync(overlayBitmap)))
        fillBitmap.eraseColor(AndroidColor.WHITE)
        overlayBitmap.eraseColor(AndroidColor.TRANSPARENT)
        redrawTick++
        scheduleProgressEvaluation()
    }

    fun dispose() {
        if (isDisposed) return
        isDisposed = true
        progressJob?.cancel()
        historyScope.cancel()
        undoStack.clear()
        redoStack.clear()
        if (!strokeTempBitmap.isRecycled) strokeTempBitmap.recycle()
        activeClipMaskBitmap?.let { if (!it.isRecycled) it.recycle() }
        activeClipMaskBitmap = null
        questHighlightMaskBitmap?.let { if (!it.isRecycled) it.recycle() }
        questHighlightMaskBitmap = null
        lineBitmap?.let { if (!it.isRecycled) it.recycle() }
        lineBitmap = null
        if (!fillBitmap.isRecycled) fillBitmap.recycle()
        if (!overlayBitmap.isRecycled) overlayBitmap.recycle()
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
    modifier: Modifier = Modifier,
    playMode: StudioPlayMode = StudioPlayMode.FREE,
    questTargetRegionId: Int? = null,
    questTargetColor: Color? = null,
    onQuestMatch: ((Int) -> Unit)? = null,
    onQuestWrongColor: (() -> Unit)? = null,
    onQuestWrongRegion: (() -> Unit)? = null,
    selectedNumberSlot: Int = 0,
    onNumberMatch: ((Int) -> Unit)? = null,
    onNumberMismatch: ((Int) -> Unit)? = null,
    tracingGuide: TracingGuide = TracingGuide.NONE,
    activeFrame: ArtworkFrame = ArtworkFrame.NONE
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    val rippleProgress = remember { Animatable(1f) }
    var rippleCenter by remember { mutableStateOf(Offset.Zero) }
    var rippleColor by remember { mutableStateOf(Color.Transparent) }

    val currentPlayMode by rememberUpdatedState(playMode)
    val currentQuestRegionId by rememberUpdatedState(questTargetRegionId)
    val currentQuestColor by rememberUpdatedState(questTargetColor)
    val currentSelectedNumberSlot by rememberUpdatedState(selectedNumberSlot)
    val currentOnQuestMatch by rememberUpdatedState(onQuestMatch)
    val currentOnQuestWrongColor by rememberUpdatedState(onQuestWrongColor)
    val currentOnQuestWrongRegion by rememberUpdatedState(onQuestWrongRegion)
    val currentOnNumberMatch by rememberUpdatedState(onNumberMatch)
    val currentOnNumberMismatch by rememberUpdatedState(onNumberMismatch)

    val ripplePaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    }
    val badgeBgPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = AndroidColor.argb(236, 255, 253, 246)
        }
    }
    val badgeBorderPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.2f
            color = AndroidColor.parseColor("#2B3448")
        }
    }
    val badgeTextPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#2B3448")
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }
    val questHaloFillPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    }
    val questHaloRingPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    }
    val questRegionTintPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG)
    }
    val questStarPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            color = AndroidColor.parseColor("#2B3448")
        }
    }
    val tracingGuidePaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 9f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            pathEffect = DashPathEffect(floatArrayOf(22f, 18f), 0f)
            color = AndroidColor.argb(120, 44, 62, 80)
        }
    }

    val questTintFilter = remember(questTargetColor) {
        val hintColor = questTargetColor ?: Color(0xFFFFB300)
        PorterDuffColorFilter(Color(hintColor.red, hintColor.green, hintColor.blue, 1f).toArgb(), PorterDuff.Mode.SRC_IN)
    }

    val questPulse = if (
        (playMode == StudioPlayMode.COLOR_QUEST && questTargetRegionId != null) ||
        playMode == StudioPlayMode.COLOR_BY_NUMBER
    ) {
        val inf = rememberInfiniteTransition(label = "quest_halo")
        val p by inf.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(850, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "quest_halo_p"
        )
        p
    } else {
        0f
    }

    LaunchedEffect(controller.page.id) {
        controller.prepareLineArt(context)
    }

    DisposableEffect(controller) {
        onDispose { controller.dispose() }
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
                        if (controller.isRestoring || controller.isDisposed) return@awaitEachGesture
                        val viewW = size.width.toFloat()
                        val viewH = size.height.toFloat()
                        controller.updateViewportBounds(viewW, viewH)

                        if (controller.isPanMode) {
                            down.consume()
                            runPinchPanLoop(
                                controller = controller,
                                firstEvent = null,
                                allowSingleFingerPan = true,
                                viewW = viewW,
                                viewH = viewH,
                                initialSinglePos = down.position
                            )
                            return@awaitEachGesture
                        }

                        when {
                            (brush == BrushType.FILL_BUCKET && !controller.page.isFreeDraw) ||
                                brush == BrushType.STICKER -> {
                                var cancelledByDragOrPinch = false
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val pressed = event.changes.filter { it.pressed }
                                    if (pressed.size >= 2) {
                                        runPinchPanLoop(
                                            controller = controller,
                                            firstEvent = event,
                                            allowSingleFingerPan = false,
                                            viewW = viewW,
                                            viewH = viewH
                                        )
                                        cancelledByDragOrPinch = true
                                        break
                                    }
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                    if (!change.pressed) {
                                        if (!cancelledByDragOrPinch) {
                                            val pt = controller.screenToCanvas(change.position, viewW, viewH)
                                            if (brush == BrushType.FILL_BUCKET) {
                                                val tappedRegionId = controller.lookupRegionId(pt.x, pt.y)
                                                when (currentPlayMode) {
                                                    StudioPlayMode.COLOR_QUEST -> {
                                                        val expectedRegion = currentQuestRegionId
                                                        val expectedColor = currentQuestColor
                                                        when {
                                                            expectedRegion != null && expectedColor != null && tappedRegionId == expectedRegion -> {
                                                                if (selectedColor.toArgb() == expectedColor.toArgb()) {
                                                                    val changed = controller.fillAt(pt.x, pt.y, selectedColor)
                                                                    rippleCenter = pt
                                                                    rippleColor = selectedColor
                                                                    scope.launch {
                                                                        rippleProgress.snapTo(0f)
                                                                        rippleProgress.animateTo(1f, tween(360))
                                                                    }
                                                                    if (changed) onFillFeedback()
                                                                    currentOnQuestMatch?.invoke(tappedRegionId)
                                                                } else {
                                                                    currentOnQuestWrongColor?.invoke()
                                                                }
                                                            }
                                                            tappedRegionId > 0 && controller.interiorRegions.any { it.id == tappedRegionId } -> {
                                                                currentOnQuestWrongRegion?.invoke()
                                                            }
                                                        }
                                                    }
                                                    StudioPlayMode.COLOR_BY_NUMBER -> {
                                                        val expectedSlot = controller.colorByNumberMap[tappedRegionId]
                                                        if (expectedSlot != null && expectedSlot != currentSelectedNumberSlot) {
                                                            currentOnNumberMismatch?.invoke(expectedSlot + 1)
                                                        } else {
                                                            val changed = controller.fillAt(pt.x, pt.y, selectedColor)
                                                            rippleCenter = pt
                                                            rippleColor = selectedColor
                                                            scope.launch {
                                                                rippleProgress.snapTo(0f)
                                                                rippleProgress.animateTo(1f, tween(360))
                                                            }
                                                            if (changed) onFillFeedback()
                                                            if (expectedSlot != null) {
                                                                currentOnNumberMatch?.invoke(expectedSlot + 1)
                                                            }
                                                        }
                                                    }
                                                    StudioPlayMode.FREE -> {
                                                        val changed = controller.fillAt(pt.x, pt.y, selectedColor)
                                                        rippleCenter = pt
                                                        rippleColor = selectedColor
                                                        scope.launch {
                                                            rippleProgress.snapTo(0f)
                                                            rippleProgress.animateTo(1f, tween(360))
                                                        }
                                                        if (changed) onFillFeedback()
                                                    }
                                                }
                                            } else {
                                                controller.stampSticker(
                                                    selectedSticker,
                                                    pt.x,
                                                    pt.y,
                                                    selectedColor,
                                                    size = (brushSize * 2.2f).coerceIn(48f, 118f)
                                                )
                                                onStickerFeedback(selectedSticker)
                                            }
                                        }
                                        change.consume()
                                        break
                                    }
                                    if ((change.position - down.position).getDistance() > 28f) {
                                        cancelledByDragOrPinch = true
                                    }
                                }
                            }

                            else -> {
                                val downPos = down.position
                                val downTime = down.uptimeMillis
                                val effectiveBrush = if (brush == BrushType.FILL_BUCKET) BrushType.MARKER else brush
                                var strokeStarted = false
                                try {
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val pressed = event.changes.filter { it.pressed }
                                        if (!strokeStarted && pressed.size >= 2) {
                                            runPinchPanLoop(
                                                controller = controller,
                                                firstEvent = event,
                                                allowSingleFingerPan = false,
                                                viewW = viewW,
                                                viewH = viewH
                                            )
                                            break
                                        }
                                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                        if (!change.pressed) {
                                            if (!strokeStarted) {
                                                val pt = controller.screenToCanvas(downPos, viewW, viewH)
                                                controller.beginStroke(
                                                    pt.x, pt.y,
                                                    effectiveBrush, selectedColor, brushSize, smartBumper
                                                )
                                                onStrokeSound()
                                                controller.endStroke()
                                            } else {
                                                controller.endStroke()
                                                onDrawingActiveChanged(false)
                                                strokeStarted = false
                                            }
                                            change.consume()
                                            break
                                        }

                                        if (!strokeStarted) {
                                            val dist = (change.position - downPos).getDistance()
                                            val dt = change.uptimeMillis - downTime
                                            if (dist >= 10f || dt >= 70L) {
                                                strokeStarted = true
                                                onDrawingActiveChanged(true)
                                                val p0 = controller.screenToCanvas(downPos, viewW, viewH)
                                                controller.beginStroke(
                                                    p0.x, p0.y,
                                                    effectiveBrush, selectedColor, brushSize, smartBumper
                                                )
                                                val p1 = controller.screenToCanvas(change.position, viewW, viewH)
                                                controller.moveStroke(
                                                    p1.x, p1.y,
                                                    effectiveBrush, selectedColor, brushSize
                                                )
                                                onStrokeSound()
                                                change.consume()
                                            }
                                        } else if (change.positionChanged()) {
                                            val pt = controller.screenToCanvas(change.position, viewW, viewH)
                                            controller.moveStroke(
                                                pt.x, pt.y,
                                                effectiveBrush, selectedColor, brushSize
                                            )
                                            change.consume()
                                        }
                                    }
                                } finally {
                                    if (strokeStarted) {
                                        controller.endStroke()
                                        onDrawingActiveChanged(false)
                                    }
                                }
                            }
                        }
                    }
                }
        ) {
            @Suppress("UNUSED_VARIABLE")
            val redrawToken = tick

            val side = minOf(size.width, size.height)
            val cx = size.width / 2f
            val cy = size.height / 2f
            val offsetX = (size.width - side) / 2f
            val offsetY = (size.height - side) / 2f
            val scale = side / sizeF
            val zoom = controller.zoomScale
            val panX = controller.panX
            val panY = controller.panY

            drawIntoCanvas { canvas ->
                if (controller.isDisposed || controller.fillBitmap.isRecycled || controller.overlayBitmap.isRecycled) {
                    return@drawIntoCanvas
                }
                val native = canvas.nativeCanvas
                native.save()
                native.translate(cx + panX, cy + panY)
                native.scale(zoom, zoom)
                native.translate(-cx, -cy)
                native.translate(offsetX, offsetY)
                native.scale(scale, scale)

                // Layer 1: Flood-filled base bitmap
                native.drawBitmap(controller.fillBitmap, 0f, 0f, null)

                // Layer 2: Permanent freehand brush / sticker overlay
                native.drawBitmap(controller.overlayBitmap, 0f, 0f, null)

                // Layer 2b: Active stroke clipped live by Smart Bumper
                controller.drawActivePreviewLayer(native)

                // Layer 2c: Shimmering full-region highlight under outlines for Quest mode
                if (playMode == StudioPlayMode.COLOR_QUEST && questTargetRegionId != null) {
                    val mask = controller.getRegionHighlightMask(questTargetRegionId)
                    if (mask != null && !mask.isRecycled) {
                        questRegionTintPaint.colorFilter = questTintFilter
                        questRegionTintPaint.alpha = (78 + (questPulse * 112)).roundToInt().coerceIn(60, 210)
                        native.drawBitmap(mask, 0f, 0f, questRegionTintPaint)
                    }
                }

                // Layer 3: Crisp storybook line-art overlay on top (filtered when zoomed in)
                controller.lineBitmap?.takeIf { !it.isRecycled }?.let {
                    native.drawBitmap(it, 0f, 0f, if (zoom > 1.02f) controller.lineDrawPaint else null)
                }

                // Layer 3a: Optional dotted Guided Tracing lines for Free Draw
                if (controller.page.isFreeDraw && tracingGuide != TracingGuide.NONE) {
                    drawTracingGuide(native, tracingGuide, tracingGuidePaint)
                }

                // Layer 3b: Color-by-Number badges inside uncolored interior regions + active number pulse hint
                if (playMode == StudioPlayMode.COLOR_BY_NUMBER) {
                    val numberMap = controller.colorByNumberMap
                    val coloredIds = controller.coloredRegionIds
                    for (region in controller.interiorRegions) {
                        val slot = numberMap[region.id] ?: continue
                        if (coloredIds.contains(region.id)) continue
                        val badgeR = (sqrt(region.pixelCount.toFloat()) * 0.22f).coerceIn(11f, 22f)
                        val isMatchingSelected = slot == selectedNumberSlot
                        if (isMatchingSelected) {
                            val haloR = badgeR * (1.28f + questPulse * 0.42f)
                            questHaloFillPaint.color = Color(
                                1f, 0.78f, 0.12f,
                                0.24f + questPulse * 0.18f
                            ).toArgb()
                            questHaloRingPaint.strokeWidth = 3.2f
                            questHaloRingPaint.color = Color(
                                1f, 0.68f, 0f,
                                0.92f - questPulse * 0.30f
                            ).toArgb()
                            native.drawCircle(region.labelX, region.labelY, haloR, questHaloFillPaint)
                            native.drawCircle(region.labelX, region.labelY, haloR, questHaloRingPaint)
                            badgeBgPaint.color = AndroidColor.argb(248, 255, 241, 168)
                        } else {
                            badgeBgPaint.color = AndroidColor.argb(236, 255, 253, 246)
                        }
                        native.drawCircle(region.labelX, region.labelY, badgeR, badgeBgPaint)
                        native.drawCircle(region.labelX, region.labelY, badgeR, badgeBorderPaint)
                        badgeTextPaint.textSize = badgeR * 1.18f
                        val fm = badgeTextPaint.fontMetrics
                        val textY = region.labelY - (fm.ascent + fm.descent) / 2f
                        native.drawText((slot + 1).toString(), region.labelX, textY, badgeTextPaint)
                    }
                    badgeBgPaint.color = AndroidColor.argb(236, 255, 253, 246)
                }

                // Layer 3c: High-visibility pulsing target beacon on Quest region
                if (playMode == StudioPlayMode.COLOR_QUEST && questTargetRegionId != null) {
                    val targetRegion = controller.interiorRegions.firstOrNull { it.id == questTargetRegionId }
                    if (targetRegion != null) {
                        val hintColor = questTargetColor ?: Color(0xFFFFB300)
                        val baseR = (sqrt(targetRegion.pixelCount.toFloat()) * 0.34f).coerceIn(28f, 48f)
                        val pulseR = baseR * (0.95f + questPulse * 0.42f)

                        // Warm golden outer glow ring + crisp dark contrast outline
                        questHaloFillPaint.color = Color(1f, 0.78f, 0.1f, 0.28f + questPulse * 0.24f).toArgb()
                        native.drawCircle(targetRegion.labelX, targetRegion.labelY, pulseR, questHaloFillPaint)

                        questHaloRingPaint.strokeWidth = 7f
                        questHaloRingPaint.color = AndroidColor.argb(230, 255, 179, 0)
                        native.drawCircle(targetRegion.labelX, targetRegion.labelY, pulseR, questHaloRingPaint)

                        questHaloRingPaint.strokeWidth = 3f
                        questHaloRingPaint.color = AndroidColor.parseColor("#2B3448")
                        native.drawCircle(targetRegion.labelX, targetRegion.labelY, pulseR + 2f, questHaloRingPaint)

                        // Crisp inner color dot with dark rim + white ring
                        val coreR = (baseR * 0.56f).coerceIn(16f, 24f)
                        badgeBgPaint.color = AndroidColor.WHITE
                        native.drawCircle(targetRegion.labelX, targetRegion.labelY, coreR + 3f, badgeBgPaint)
                        badgeBorderPaint.strokeWidth = 3f
                        native.drawCircle(targetRegion.labelX, targetRegion.labelY, coreR + 3f, badgeBorderPaint)

                        questHaloFillPaint.color = hintColor.toArgb()
                        native.drawCircle(targetRegion.labelX, targetRegion.labelY, coreR - 1f, questHaloFillPaint)

                        val isDarkCore = (hintColor.red * 0.299f + hintColor.green * 0.587f + hintColor.blue * 0.114f) < 0.55f
                        questStarPaint.color = if (isDarkCore) AndroidColor.WHITE else AndroidColor.parseColor("#2B3448")
                        questStarPaint.textSize = coreR * 1.15f
                        val fm = questStarPaint.fontMetrics
                        val starY = targetRegion.labelY - (fm.ascent + fm.descent) / 2f
                        native.drawText("★", targetRegion.labelX, starY, questStarPaint)
                    }
                }

                // Joyful tap ripple on fill
                if (rippleProgress.value < 0.99f) {
                    val p = rippleProgress.value
                    ripplePaint.strokeWidth = 9f * (1f - p) + 2f
                    ripplePaint.color = Color(
                        rippleColor.red,
                        rippleColor.green,
                        rippleColor.blue,
                        (1f - p) * 0.75f
                    ).toArgb()
                    native.drawCircle(rippleCenter.x, rippleCenter.y, 16f + p * 95f, ripplePaint)
                }

                // Optional decorative Artwork Frame preview around canvas border
                if (activeFrame != ArtworkFrame.NONE) {
                    ArtworkStorage.drawFrame(native, sizeF, activeFrame)
                }

                native.restore()
            }
        }
    }
}

private fun drawTracingGuide(native: AndroidCanvas, guide: TracingGuide, paint: Paint) {
    val path = AndroidPath()
    when (guide) {
        TracingGuide.NONE -> return
        TracingGuide.LETTER_A -> {
            path.moveTo(400f, 150f); path.lineTo(190f, 650f)
            path.moveTo(400f, 150f); path.lineTo(610f, 650f)
            path.moveTo(270f, 470f); path.lineTo(530f, 470f)
        }
        TracingGuide.NUMBERS_123 -> {
            // 1
            path.moveTo(145f, 320f); path.lineTo(205f, 240f); path.lineTo(205f, 560f)
            // 2
            path.moveTo(325f, 300f)
            path.cubicTo(325f, 210f, 475f, 210f, 475f, 320f)
            path.cubicTo(475f, 415f, 330f, 465f, 325f, 560f)
            path.lineTo(480f, 560f)
            // 3
            path.moveTo(570f, 275f)
            path.cubicTo(680f, 210f, 695f, 375f, 595f, 395f)
            path.cubicTo(705f, 415f, 690f, 595f, 565f, 540f)
        }
        TracingGuide.FISH -> {
            path.addOval(RectF(170f, 250f, 540f, 550f), AndroidPath.Direction.CW)
            path.moveTo(540f, 400f); path.lineTo(685f, 280f); path.lineTo(685f, 520f); path.close()
            path.addCircle(275f, 365f, 22f, AndroidPath.Direction.CW)
        }
        TracingGuide.HOUSE -> {
            path.moveTo(155f, 365f); path.lineTo(400f, 155f); path.lineTo(645f, 365f); path.close()
            path.addRect(RectF(210f, 365f, 590f, 665f), AndroidPath.Direction.CW)
            path.addRect(RectF(345f, 485f, 455f, 665f), AndroidPath.Direction.CW)
        }
        TracingGuide.FLOWER -> {
            path.addCircle(400f, 315f, 65f, AndroidPath.Direction.CW)
            for (i in 0 until 6) {
                val a = Math.toRadians(i * 60.0)
                val px = 400f + (135f * cos(a)).toFloat()
                val py = 315f + (135f * sin(a)).toFloat()
                path.addCircle(px, py, 68f, AndroidPath.Direction.CW)
            }
            path.moveTo(400f, 445f); path.lineTo(400f, 685f)
        }
        TracingGuide.ROCKET -> {
            path.moveTo(400f, 125f)
            path.cubicTo(525f, 255f, 525f, 475f, 480f, 575f)
            path.lineTo(320f, 575f)
            path.cubicTo(275f, 475f, 275f, 255f, 400f, 125f)
            path.moveTo(315f, 475f); path.lineTo(225f, 595f); path.lineTo(325f, 575f)
            path.moveTo(485f, 475f); path.lineTo(575f, 595f); path.lineTo(475f, 575f)
            path.addCircle(400f, 335f, 52f, AndroidPath.Direction.CW)
        }
    }
    native.drawPath(path, paint)
}

private suspend fun AwaitPointerEventScope.runPinchPanLoop(
    controller: ColoringCanvasController,
    firstEvent: PointerEvent?,
    allowSingleFingerPan: Boolean,
    viewW: Float,
    viewH: Float,
    initialSinglePos: Offset? = null
) {
    var prevMode = if (allowSingleFingerPan && initialSinglePos != null) 1 else 0
    var prevCentroid: Offset? = initialSinglePos
    var prevSpan: Float? = null

    fun step(pressed: List<PointerInputChange>) {
        if (pressed.size >= 2) {
            var sumX = 0f
            var sumY = 0f
            pressed.forEach { p ->
                sumX += p.position.x
                sumY += p.position.y
            }
            val centroid = Offset(sumX / pressed.size, sumY / pressed.size)
            var spanSum = 0f
            pressed.forEach { p ->
                spanSum += (p.position - centroid).getDistance()
            }
            val span = (spanSum / pressed.size).coerceAtLeast(1f)
            val anchor = prevCentroid
            val oldSpan = prevSpan
            if (prevMode == 2 && anchor != null && oldSpan != null && oldSpan > 6f) {
                val factor = (span / oldSpan).coerceIn(0.8f, 1.25f)
                controller.applyPinchTransform(anchor, centroid, factor, viewW, viewH)
            }
            prevMode = 2
            prevCentroid = centroid
            prevSpan = span
        } else if (pressed.size == 1 && allowSingleFingerPan) {
            val pos = pressed[0].position
            val anchor = prevCentroid
            if (prevMode == 1 && anchor != null) {
                controller.applyPanDelta(
                    pos.x - anchor.x,
                    pos.y - anchor.y,
                    viewW,
                    viewH
                )
            }
            prevMode = 1
            prevCentroid = pos
            prevSpan = null
        } else {
            prevMode = 0
            prevCentroid = null
            prevSpan = null
        }
        pressed.forEach { it.consume() }
    }

    if (firstEvent != null) {
        val initPressed = firstEvent.changes.filter { it.pressed }
        if (initPressed.isNotEmpty()) step(initPressed)
    }

    while (true) {
        val event = awaitPointerEvent()
        val pressed = event.changes.filter { it.pressed }
        if (pressed.isEmpty()) break
        step(pressed)
    }
}
