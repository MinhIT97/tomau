package vn.tomau.kids.data

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Rect
import android.os.Build
import android.os.Environment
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

    private val dir: File
        get() = File(context.filesDir, "artworks").apply { if (!exists()) mkdirs() }

    suspend fun saveArtwork(
        artworkId: String?,
        page: ColoringPage,
        fillBitmap: Bitmap?,
        overlayBitmap: Bitmap?
    ): SavedArtwork = withContext(Dispatchers.IO) {
        val id = artworkId ?: "art_${page.id}_${System.currentTimeMillis()}"
        val now = System.currentTimeMillis()

        val lineBitmap = if (page.lineResId != 0) {
            BitmapFactory.decodeResource(context.resources, page.lineResId)
        } else {
            null
        }
        val composite = renderCompositeBitmap(fillBitmap, overlayBitmap, lineBitmap, sizePx = 800)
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
        dir.listFiles()?.forEach { it.delete() }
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
            resolver.openOutputStream(uri)?.use { out ->
                file.inputStream().use { input -> input.copyTo(out) }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            true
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

    fun shareImageFile(imagePath: String, title: String, activityContext: Context) {
        runCatching {
            val src = File(imagePath)
            if (!src.exists()) return
            val exportDir = File(context.cacheDir, "exports").apply { if (!exists()) mkdirs() }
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

    companion object {
        fun renderCompositeBitmap(
            fillBitmap: Bitmap?,
            overlayBitmap: Bitmap?,
            lineBitmap: Bitmap?,
            sizePx: Int = 800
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
            return bitmap
        }
    }
}
