package vn.tomau.kids.data

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.print.pdf.PrintedPdfDocument
import android.provider.MediaStore
import androidx.core.content.FileProvider
import androidx.print.PrintHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

/**
 * Offline-only artwork persistence inside context.filesDir/artworks/.
 * Requires ZERO storage permissions. Exports to MediaStore / PrintHelper only from Parental Gate.
 */
class ArtworkStorage(private val context: Context) {

    @Volatile
    var activeProfileId: String = KidProfile.CAT.id

    private val dir: File
        get() = File(
            context.filesDir,
            if (activeProfileId == KidProfile.CAT.id) "artworks" else "artworks_$activeProfileId"
        ).apply { if (!exists()) mkdirs() }

    suspend fun saveArtwork(
        artworkId: String?,
        page: ColoringPage,
        fillBitmap: Bitmap?,
        overlayBitmap: Bitmap?,
        frame: ArtworkFrame = ArtworkFrame.NONE
    ): SavedArtwork = withContext(Dispatchers.IO) {
        val id = artworkId ?: "art_${page.id}_${System.currentTimeMillis()}"
        val now = System.currentTimeMillis()

        val lineBitmap = if (page.lineResId != 0) {
            BitmapFactory.decodeResource(context.resources, page.lineResId)
        } else {
            null
        }
        val composite = renderCompositeBitmap(fillBitmap, overlayBitmap, lineBitmap, sizePx = 800, frame = frame)
        val thumbFile = File(dir, "$id.png")
        FileOutputStream(thumbFile).use { out ->
            composite.compress(Bitmap.CompressFormat.PNG, 92, out)
        }
        composite.recycle()
        lineBitmap?.recycle()

        val fillFile = File(dir, "${id}_fill.png")
        var fillPath: String? = null
        if (fillBitmap != null && !fillBitmap.isRecycled) {
            FileOutputStream(fillFile).use { out ->
                fillBitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            fillPath = fillFile.absolutePath
        } else if (fillFile.exists()) {
            fillFile.delete()
        }

        val overlayFile = File(dir, "${id}_overlay.png")
        var overlayPath: String? = null
        if (overlayBitmap != null && !overlayBitmap.isRecycled) {
            FileOutputStream(overlayFile).use { out ->
                overlayBitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            overlayPath = overlayFile.absolutePath
        } else if (overlayFile.exists()) {
            overlayFile.delete()
        }

        val meta = JSONObject().apply {
            put("id", id)
            put("pageId", page.id)
            put("titleVi", page.titleVi)
            put("titleEn", page.titleEn)
            put("updatedAtMillis", now)
            put("thumbnailPath", thumbFile.absolutePath)
            put("fillPath", fillPath ?: "")
            put("overlayPath", overlayPath ?: "")
        }
        File(dir, "$id.json").writeText(meta.toString())

        SavedArtwork(
            id = id,
            pageId = page.id,
            titleVi = page.titleVi,
            titleEn = page.titleEn,
            updatedAtMillis = now,
            thumbnailPath = thumbFile.absolutePath,
            fillPath = fillPath,
            overlayPath = overlayPath
        )
    }

    suspend fun loadAllArtworks(): List<SavedArtwork> = withContext(Dispatchers.IO) {
        val files = dir.listFiles { f -> f.extension == "json" } ?: return@withContext emptyList()
        files.mapNotNull { file ->
            runCatching {
                val obj = JSONObject(file.readText())
                val thumbPath = obj.getString("thumbnailPath")
                if (!File(thumbPath).exists()) return@runCatching null
                val fillRaw = obj.optString("fillPath", "")
                val overlayRaw = obj.optString("overlayPath", "")
                SavedArtwork(
                    id = obj.getString("id"),
                    pageId = obj.getString("pageId"),
                    titleVi = obj.optString("titleVi", "Tranh của bé"),
                    titleEn = obj.optString("titleEn", "My Artwork"),
                    updatedAtMillis = obj.optLong("updatedAtMillis", 0L),
                    thumbnailPath = thumbPath,
                    fillPath = fillRaw.takeIf { it.isNotEmpty() && File(it).exists() },
                    overlayPath = overlayRaw.takeIf { it.isNotEmpty() && File(it).exists() }
                )
            }.getOrNull()
        }.sortedByDescending { it.updatedAtMillis }
    }

    suspend fun deleteArtwork(id: String) = withContext(Dispatchers.IO) {
        listOf("$id.json", "$id.png", "${id}_fill.png", "${id}_overlay.png").forEach { name ->
            File(dir, name).takeIf { it.exists() }?.delete()
        }
    }

    suspend fun deleteAllArtworks() = withContext(Dispatchers.IO) {
        KidProfile.entries.forEach { profile ->
            val pDir = File(
                context.filesDir,
                if (profile.id == KidProfile.CAT.id) "artworks" else "artworks_${profile.id}"
            )
            pDir.listFiles()?.forEach { it.delete() }
        }
    }

    suspend fun loadMutableBitmap(path: String?): Bitmap? = withContext(Dispatchers.IO) {
        if (path.isNullOrBlank()) return@withContext null
        val file = File(path)
        if (!file.exists()) return@withContext null
        runCatching {
            val opts = BitmapFactory.Options().apply { inMutable = true }
            BitmapFactory.decodeFile(file.absolutePath, opts)
        }.getOrNull()
    }

    suspend fun exportToGallery(artwork: SavedArtwork): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val file = File(artwork.thumbnailPath)
            if (!file.exists()) return@runCatching false
            val displayName = "BeTapTo_${artwork.pageId}_${System.currentTimeMillis()}.png"
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/BeTapTo")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return@runCatching false
            try {
                val out = resolver.openOutputStream(uri)
                if (out == null) {
                    resolver.delete(uri, null, null)
                    return@runCatching false
                }
                out.use { stream ->
                    file.inputStream().use { input -> input.copyTo(stream) }
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    values.clear()
                    values.put(MediaStore.Images.Media.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                }
                true
            } catch (t: Throwable) {
                runCatching { resolver.delete(uri, null, null) }
                throw t
            }
        }.getOrDefault(false)
    }

    fun printArtwork(artwork: SavedArtwork, activityContext: Context) {
        runCatching {
            val bmp = BitmapFactory.decodeFile(artwork.thumbnailPath) ?: return
            val helper = PrintHelper(activityContext)
            helper.scaleMode = PrintHelper.SCALE_MODE_FIT
            helper.printBitmap("BeTapTo_${artwork.pageId}", bmp)
        }
    }

    suspend fun prepareBlankShareFile(page: ColoringPage): String? = withContext(Dispatchers.IO) {
        runCatching {
            val exportDir = File(context.cacheDir, "exports").apply { if (!exists()) mkdirs() }
            pruneOldExports(exportDir)
            val outFile = File(exportDir, "preview_${page.id}.png")
            val lineBmp = if (page.lineResId != 0) {
                BitmapFactory.decodeResource(context.resources, page.lineResId)
            } else {
                null
            }
            val bmp = renderCompositeBitmap(null, null, lineBmp, sizePx = 800)
            FileOutputStream(outFile).use { out ->
                bmp.compress(Bitmap.CompressFormat.PNG, 92, out)
            }
            bmp.recycle()
            lineBmp?.recycle()
            outFile.absolutePath
        }.getOrNull()
    }

    fun shareImageFile(imagePath: String, title: String, activityContext: Context) {
        runCatching {
            val src = File(imagePath)
            if (!src.exists()) return
            val exportDir = File(context.cacheDir, "exports").apply { if (!exists()) mkdirs() }
            pruneOldExports(exportDir)
            val outFile = File(exportDir, "BeTapTo_${System.currentTimeMillis()}.png")
            src.copyTo(outFile, overwrite = true)

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, title)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, title)
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            activityContext.startActivity(chooser)
        }
    }

    private fun pruneOldExports(exportDir: File) {
        val cutoff = System.currentTimeMillis() - 24L * 60L * 60L * 1000L
        exportDir.listFiles()?.forEach { file ->
            if (file.lastModified() < cutoff) {
                file.delete()
            }
        }
    }

    fun printBlankLineArt(page: ColoringPage, activityContext: Context) {
        runCatching {
            val lineBmp = if (page.lineResId != 0) {
                BitmapFactory.decodeResource(context.resources, page.lineResId)
            } else {
                null
            }
            val bmp = renderCompositeBitmap(null, null, lineBmp, sizePx = 1000)
            lineBmp?.recycle()
            val helper = PrintHelper(activityContext)
            helper.scaleMode = PrintHelper.SCALE_MODE_FIT
            helper.printBitmap("BeTapTo_Print_${page.id}", bmp)
        }
    }

    fun printColoringPack(
        packTitle: String,
        pages: List<ColoringPage>,
        language: AppLanguage,
        activityContext: Context
    ) {
        val printablePages = pages.filter { !it.isFreeDraw && it.lineResId != 0 }
        if (printablePages.isEmpty()) return
        val printManager = activityContext.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return

        val adapter = object : PrintDocumentAdapter() {
            private var attributes: PrintAttributes? = null

            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                attributes = newAttributes
                val info = PrintDocumentInfo.Builder("BeTapTo_BoTranh.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(printablePages.size)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pageRanges: Array<out PageRange>,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                val attrs = attributes ?: PrintAttributes.Builder()
                    .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                    .setColorMode(PrintAttributes.COLOR_MODE_MONOCHROME)
                    .build()
                val pdf = PrintedPdfDocument(activityContext, attrs)
                val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = AndroidColor.parseColor("#2C3E50")
                    textAlign = Paint.Align.CENTER
                    textSize = 18f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = AndroidColor.parseColor("#546E7A")
                    textAlign = Paint.Align.CENTER
                    textSize = 11f
                }
                val imgPaint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
                val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 1.5f
                    color = AndroidColor.parseColor("#CFD8DC")
                }

                try {
                    val requestedIndices = resolveRequestedIndices(pageRanges, printablePages.size)
                    for (idx in requestedIndices) {
                        if (cancellationSignal?.isCanceled == true) {
                            callback.onWriteCancelled()
                            return
                        }
                        val coloringPage = printablePages[idx]
                        val pdfPage = pdf.startPage(idx)
                        val canvas = pdfPage.canvas
                        val cw = canvas.width.toFloat()
                        val ch = canvas.height.toFloat()
                        canvas.drawColor(AndroidColor.WHITE)

                        val titleText = "Bé Tập Tô · ${language.pick(coloringPage.titleVi, coloringPage.titleEn)}"
                        canvas.drawText(titleText, cw / 2f, 44f, titlePaint)

                        val availW = (cw - 64f).coerceAtLeast(100f)
                        val availH = (ch - 140f).coerceAtLeast(100f)
                        val side = minOf(availW, availH)
                        val left = ((cw - side) / 2f).toInt()
                        val top = (68f + (availH - side) / 2f).toInt()
                        val dst = Rect(left, top, (left + side).toInt(), (top + side).toInt())

                        val rawLine = BitmapFactory.decodeResource(context.resources, coloringPage.lineResId)
                        if (rawLine != null) {
                            val whiteSheet = renderCompositeBitmap(null, null, rawLine, sizePx = 1000)
                            rawLine.recycle()
                            canvas.drawBitmap(
                                whiteSheet,
                                Rect(0, 0, whiteSheet.width, whiteSheet.height),
                                dst,
                                imgPaint
                            )
                            whiteSheet.recycle()
                        }
                        canvas.drawRect(
                            dst.left.toFloat(),
                            dst.top.toFloat(),
                            dst.right.toFloat(),
                            dst.bottom.toFloat(),
                            borderPaint
                        )

                        val footer = "${idx + 1} / ${printablePages.size} · ${language.primary(coloringPage.factVi, coloringPage.factEn)}"
                        val trimmed = if (footer.length > 82) footer.take(79) + "..." else footer
                        canvas.drawText(trimmed, cw / 2f, ch - 26f, subPaint)

                        pdf.finishPage(pdfPage)
                    }

                    FileOutputStream(destination.fileDescriptor).use { out ->
                        pdf.writeTo(out)
                    }
                    callback.onWriteFinished(pageRanges)
                } catch (t: Throwable) {
                    callback.onWriteFailed(t.message)
                } finally {
                    pdf.close()
                }
            }
        }

        runCatching {
            printManager.print("BeTapTo_$packTitle", adapter, PrintAttributes.Builder()
                .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                .build())
        }
    }

    private fun resolveRequestedIndices(ranges: Array<out PageRange>, totalPages: Int): List<Int> {
        if (ranges.isEmpty() || ranges.any { it == PageRange.ALL_PAGES }) {
            return (0 until totalPages).toList()
        }
        val set = LinkedHashSet<Int>()
        for (r in ranges) {
            val start = r.start.coerceIn(0, (totalPages - 1).coerceAtLeast(0))
            val end = r.end.coerceIn(start, (totalPages - 1).coerceAtLeast(0))
            for (i in start..end) set.add(i)
        }
        return set.toList()
    }

    companion object {
        fun renderCompositeBitmap(
            fillBitmap: Bitmap?,
            overlayBitmap: Bitmap?,
            lineBitmap: Bitmap?,
            sizePx: Int = 800,
            frame: ArtworkFrame = ArtworkFrame.NONE
        ): Bitmap {
            val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            canvas.drawColor(AndroidColor.WHITE)

            val dst = Rect(0, 0, sizePx, sizePx)
            if (fillBitmap != null && !fillBitmap.isRecycled) {
                canvas.drawBitmap(fillBitmap, Rect(0, 0, fillBitmap.width, fillBitmap.height), dst, null)
            }
            if (overlayBitmap != null && !overlayBitmap.isRecycled) {
                canvas.drawBitmap(overlayBitmap, Rect(0, 0, overlayBitmap.width, overlayBitmap.height), dst, null)
            }
            if (lineBitmap != null && !lineBitmap.isRecycled) {
                canvas.drawBitmap(lineBitmap, Rect(0, 0, lineBitmap.width, lineBitmap.height), dst, null)
            }
            if (frame != ArtworkFrame.NONE) {
                drawFrame(canvas, sizePx.toFloat(), frame)
            }
            return bitmap
        }

        fun drawFrame(canvas: Canvas, sizeF: Float, frame: ArtworkFrame) {
            if (frame == ArtworkFrame.NONE) return
            val borderW = sizeF * 0.042f
            val half = borderW / 2f
            val rect = RectF(half, half, sizeF - half, sizeF - half)
            val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = borderW
            }
            val innerTrim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = sizeF * 0.008f
            }

            when (frame) {
                ArtworkFrame.NONE -> Unit
                ArtworkFrame.WOOD -> {
                    strokePaint.color = AndroidColor.parseColor("#A46B38")
                    canvas.drawRect(rect, strokePaint)
                    innerTrim.color = AndroidColor.parseColor("#F5D06B")
                    val inset = borderW + sizeF * 0.005f
                    canvas.drawRect(inset, inset, sizeF - inset, sizeF - inset, innerTrim)
                }
                ArtworkFrame.GOLDEN_STARS -> {
                    strokePaint.color = AndroidColor.parseColor("#FFB300")
                    canvas.drawRect(rect, strokePaint)
                    innerTrim.color = AndroidColor.parseColor("#FFF8E1")
                    val inset = borderW * 0.85f
                    canvas.drawRect(inset, inset, sizeF - inset, sizeF - inset, innerTrim)
                    drawCornerStar(canvas, borderW * 0.72f, borderW * 0.72f, sizeF * 0.028f)
                    drawCornerStar(canvas, sizeF - borderW * 0.72f, borderW * 0.72f, sizeF * 0.028f)
                    drawCornerStar(canvas, borderW * 0.72f, sizeF - borderW * 0.72f, sizeF * 0.028f)
                    drawCornerStar(canvas, sizeF - borderW * 0.72f, sizeF - borderW * 0.72f, sizeF * 0.028f)
                }
                ArtworkFrame.FAIRYTALE -> {
                    strokePaint.color = AndroidColor.parseColor("#8E5FF5")
                    canvas.drawRect(rect, strokePaint)
                    innerTrim.color = AndroidColor.parseColor("#FF85B8")
                    val inset = borderW * 0.88f
                    canvas.drawRect(inset, inset, sizeF - inset, sizeF - inset, innerTrim)
                    drawCornerStar(canvas, borderW * 0.72f, borderW * 0.72f, sizeF * 0.025f, AndroidColor.parseColor("#FFEB3B"))
                    drawCornerStar(canvas, sizeF - borderW * 0.72f, borderW * 0.72f, sizeF * 0.025f, AndroidColor.parseColor("#FFEB3B"))
                    drawCornerStar(canvas, borderW * 0.72f, sizeF - borderW * 0.72f, sizeF * 0.025f, AndroidColor.parseColor("#FFEB3B"))
                    drawCornerStar(canvas, sizeF - borderW * 0.72f, sizeF - borderW * 0.72f, sizeF * 0.025f, AndroidColor.parseColor("#FFEB3B"))
                }
            }
        }

        private fun drawCornerStar(
            canvas: Canvas,
            cx: Float,
            cy: Float,
            rOut: Float,
            fillColor: Int = AndroidColor.WHITE
        ) {
            val path = Path()
            val rIn = rOut * 0.45f
            for (i in 0 until 10) {
                val ang = Math.toRadians(-90.0 + i * 36.0)
                val r = if (i % 2 == 0) rOut else rIn
                val x = cx + (r * kotlin.math.cos(ang)).toFloat()
                val y = cy + (r * kotlin.math.sin(ang)).toFloat()
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = fillColor
            }
            canvas.drawPath(path, p)
        }
    }
}
