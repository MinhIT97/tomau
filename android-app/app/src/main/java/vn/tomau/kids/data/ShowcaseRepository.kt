package vn.tomau.kids.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Shader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.random.Random

object ShowcaseRepository {

    private val authors = listOf(
        Triple("Bé Minh Anh", "🐱", 0xFFFFE0E6L),
        Triple("Bé Bảo Nam", "🦊", 0xFFFFE8CCL),
        Triple("Bé Sóc Nâu", "🐿️", 0xFFE3F5FFL),
        Triple("Sunny Mia", "🐰", 0xFFEDE6FFL),
        Triple("Bé Gấu Trúc", "🐼", 0xFFE2F7E9L),
        Triple("Leo Artist", "🦁", 0xFFFFF4C2L)
    )

    val presetKidsProfiles = listOf(
        Triple("Bé Họa Sĩ", "🎨", 0xFFFFE8CCL),
        Triple("Bé Mèo Bông", "🐱", 0xFFFFE0E6L),
        Triple("Bé Cún Con", "🐶", 0xFFE3F5FFL),
        Triple("Bé Thỏ Ngọc", "🐰", 0xFFEDE6FFL),
        Triple("Bé Gấu Trúc", "🐼", 0xFFE2F7E9L),
        Triple("Bé Gà Vàng", "🐥", 0xFFFFF4C2L)
    )

    fun entriesForPage(pageId: String, userPosts: List<ShowcaseEntry>): List<ShowcaseEntry> {
        val pageOffset = (pageId.hashCode() and 0x7FFFFFFF) % authors.size
        val now = 1_766_100_000_000L
        val curated = ShowcaseStyle.entries.mapIndexed { idx, style ->
            val author = authors[(pageOffset + idx) % authors.size]
            val likes = when (style) {
                ShowcaseStyle.MAGIC_NIGHT -> 142 + ((pageId.hashCode() + idx * 17) and 0x3F)
                ShowcaseStyle.FESTIVE_SPARKLE -> 118 + ((pageId.hashCode() + idx * 23) and 0x3F)
                ShowcaseStyle.SUNNY_PASTEL -> 96 + ((pageId.hashCode() + idx * 11) and 0x2F)
                ShowcaseStyle.POP_ART -> 84 + ((pageId.hashCode() + idx * 19) and 0x2F)
            }
            ShowcaseEntry(
                id = "curated_${pageId}_${style.name.lowercase()}",
                pageId = pageId,
                authorName = author.first,
                avatarEmoji = author.second,
                avatarBgHex = author.third,
                style = style,
                baseLikes = likes,
                createdAtMillis = now - (idx + 1) * 3_600_000L
            )
        }
        val mine = userPosts.filter { it.pageId == pageId }
        return mine + curated
    }

    suspend fun getOrRenderShowcaseBitmap(
        context: Context,
        page: ColoringPage,
        entry: ShowcaseEntry
    ): Bitmap? = withContext(Dispatchers.Default) {
        if (entry.customImagePath != null) {
            return@withContext runCatching { BitmapFactory.decodeFile(entry.customImagePath) }.getOrNull()
        }
        val style = entry.style ?: ShowcaseStyle.SUNNY_PASTEL
        val cacheDir = File(context.cacheDir, "showcase_v1").apply { if (!exists()) mkdirs() }
        val cacheFile = File(cacheDir, "${page.id}_${style.name.lowercase()}.png")
        if (cacheFile.exists()) {
            return@withContext runCatching { BitmapFactory.decodeFile(cacheFile.absolutePath) }.getOrNull()
        }

        if (style == ShowcaseStyle.SUNNY_PASTEL && page.previewResId != 0) {
            val bmp = BitmapFactory.decodeResource(context.resources, page.previewResId)
            return@withContext bmp
        }

        if (page.lineResId == 0) return@withContext null

        val size = 380
        val rawLine = BitmapFactory.decodeResource(context.resources, page.lineResId)
            ?: return@withContext null
        val lineBmp = Bitmap.createScaledBitmap(rawLine, size, size, true)
        if (rawLine != lineBmp) rawLine.recycle()

        val linePixels = IntArray(size * size)
        lineBmp.getPixels(linePixels, 0, size, 0, 0, size, size)

        val n = size * size
        val wall = BooleanArray(n) { i -> ((linePixels[i] ushr 24) and 0xFF) >= 105 }
        val regionMap = IntArray(n)
        val queue = IntArray(n)
        var nextId = 0
        val touchesBorder = ArrayList<Boolean>(512).apply { add(false) }

        for (start in 0 until n) {
            if (wall[start] || regionMap[start] != 0) continue
            nextId++
            var hitsEdge = false
            var head = 0
            var tail = 0
            queue[tail++] = start
            regionMap[start] = nextId
            while (head < tail) {
                val curr = queue[head++]
                val x = curr % size
                val y = curr / size
                if (x == 0 || y == 0 || x == size - 1 || y == size - 1) {
                    hitsEdge = true
                }
                if (x > 0 && !wall[curr - 1] && regionMap[curr - 1] == 0) {
                    regionMap[curr - 1] = nextId; queue[tail++] = curr - 1
                }
                if (x + 1 < size && !wall[curr + 1] && regionMap[curr + 1] == 0) {
                    regionMap[curr + 1] = nextId; queue[tail++] = curr + 1
                }
                if (y > 0 && !wall[curr - size] && regionMap[curr - size] == 0) {
                    regionMap[curr - size] = nextId; queue[tail++] = curr - size
                }
                if (y + 1 < size && !wall[curr + size] && regionMap[curr + size] == 0) {
                    regionMap[curr + size] = nextId; queue[tail++] = curr + size
                }
            }
            touchesBorder.add(hitsEdge)
        }

        val palette = when (style) {
            ShowcaseStyle.MAGIC_NIGHT -> intArrayOf(
                0xFF283C66.toInt(), 0xFF24D2E8.toInt(), 0xFFFFD166.toInt(),
                0xFF7B61FF.toInt(), 0xFF34E89E.toInt(), 0xFFFF6B9D.toInt()
            )
            ShowcaseStyle.FESTIVE_SPARKLE -> intArrayOf(
                0xFFE63946.toInt(), 0xFFFFB703.toInt(), 0xFFFB8500.toInt(),
                0xFF2A9D8F.toInt(), 0xFFFF758F.toInt(), 0xFFFFE169.toInt()
            )
            ShowcaseStyle.POP_ART -> intArrayOf(
                0xFFFF2E93.toInt(), 0xFFFFE600.toInt(), 0xFF00D2FF.toInt(),
                0xFF8E5FF5.toInt(), 0xFF2EE59D.toInt(), 0xFFFF6B35.toInt()
            )
            ShowcaseStyle.SUNNY_PASTEL -> intArrayOf(
                0xFFFF8C42.toInt(), 0xFF1CC5B7.toInt(), 0xFFFFD426.toInt()
            )
        }

        val fillPixels = IntArray(n)
        for (i in 0 until n) {
            val rid = regionMap[i]
            if (rid > 0 && rid < touchesBorder.size && touchesBorder[rid]) {
                fillPixels[i] = AndroidColor.TRANSPARENT
            } else if (rid > 0) {
                fillPixels[i] = palette[(rid - 1) % palette.size]
            } else {
                // 1-px dilation for wall
                val px = i % size
                val py = i / size
                val neighbor = when {
                    px > 0 && regionMap[i - 1] > 0 -> regionMap[i - 1]
                    px + 1 < size && regionMap[i + 1] > 0 -> regionMap[i + 1]
                    py > 0 && regionMap[i - size] > 0 -> regionMap[i - size]
                    py + 1 < size && regionMap[i + size] > 0 -> regionMap[i + size]
                    else -> 0
                }
                fillPixels[i] = if (neighbor > 0 && neighbor < touchesBorder.size && !touchesBorder[neighbor]) {
                    palette[(neighbor - 1) % palette.size]
                } else {
                    AndroidColor.TRANSPARENT
                }
            }
        }

        val outBmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(outBmp)

        // Rich artistic background gradient
        val (bgTop, bgBottom) = when (style) {
            ShowcaseStyle.MAGIC_NIGHT -> 0xFF0F1B35.toInt() to 0xFF263868.toInt()
            ShowcaseStyle.FESTIVE_SPARKLE -> 0xFF3E1828.toInt() to 0xFF6B2A3E.toInt()
            ShowcaseStyle.POP_ART -> 0xFF16A0FF.toInt() to 0xFF42E2B8.toInt()
            ShowcaseStyle.SUNNY_PASTEL -> 0xFFFFF5DB.toInt() to 0xFFFFE5CC.toInt()
        }
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, size.toFloat(), size.toFloat(), bgTop, bgBottom, Shader.TileMode.CLAMP)
        }
        canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), bgPaint)

        // Glowing bokeh / stars for Night & Festive styles
        if (style == ShowcaseStyle.MAGIC_NIGHT || style == ShowcaseStyle.FESTIVE_SPARKLE) {
            val rng = Random(page.id.hashCode() + style.ordinal * 99)
            val bokehPaint = Paint(Paint.ANTI_ALIAS_FLAG)
            repeat(18) {
                val bx = rng.nextFloat() * size
                val by = rng.nextFloat() * size
                val br = 4f + rng.nextFloat() * 14f
                bokehPaint.color = if (style == ShowcaseStyle.MAGIC_NIGHT) {
                    AndroidColor.argb(95, 110, 235, 255)
                } else {
                    AndroidColor.argb(110, 255, 220, 120)
                }
                canvas.drawCircle(bx, by, br, bokehPaint)
            }
        }

        val fillBmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        fillBmp.setPixels(fillPixels, 0, size, 0, 0, size, size)
        canvas.drawBitmap(fillBmp, 0f, 0f, null)
        fillBmp.recycle()

        // Render glowing bright outline in dark modes, crisp dark outline in light modes
        if (style == ShowcaseStyle.MAGIC_NIGHT || style == ShowcaseStyle.FESTIVE_SPARKLE) {
            val tintedLine = IntArray(n)
            val glowColor = if (style == ShowcaseStyle.MAGIC_NIGHT) 0xFF9DF0FF else 0xFFFFE6A7
            for (i in 0 until n) {
                val a = (linePixels[i] ushr 24) and 0xFF
                tintedLine[i] = (a shl 24) or (glowColor.toInt() and 0x00FFFFFF)
            }
            lineBmp.setPixels(tintedLine, 0, size, 0, 0, size, size)
        }
        canvas.drawBitmap(lineBmp, Rect(0, 0, size, size), Rect(0, 0, size, size), null)
        lineBmp.recycle()

        runCatching {
            FileOutputStream(cacheFile).use { out ->
                outBmp.compress(Bitmap.CompressFormat.PNG, 90, out)
            }
        }
        outBmp
    }
}
