package com.example.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import android.util.LruCache
import com.example.model.ZoomMode
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

data class OpenedPdfMetadata(
    val uri: Uri,
    val title: String,
    val pageCount: Int,
    val thumbnailPath: String?
)

/**
 * Lightweight, thread-safe PDF rendering engine built exclusively on Android's native
 * [android.graphics.pdf.PdfRenderer] (zero native .so bloat for Smart TVs).
 */
class PdfEngine(private val context: Context) {

    private val renderMutex = Mutex()
    private var fileDescriptor: ParcelFileDescriptor? = null
    private var pdfRenderer: PdfRenderer? = null
    private var currentUri: Uri? = null

    // Keep up to ~28 MB of recently rendered pages in RAM for instant D-pad page flips
    private val pageCache = object : LruCache<String, Bitmap>(28 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int {
            return (value.byteCount / 1024).coerceAtLeast(1)
        }
    }

    suspend fun openDocument(uri: Uri): Result<OpenedPdfMetadata> = withContext(Dispatchers.IO) {
        renderMutex.withLock {
            runCatching {
                closeLocked()
                val pfd = context.contentResolver.openFileDescriptor(uri, "r")
                    ?: throw IllegalStateException("Unable to open PDF file descriptor.")
                val renderer = try {
                    PdfRenderer(pfd)
                } catch (t: Throwable) {
                    runCatching { pfd.close() }
                    throw t
                }
                if (renderer.pageCount <= 0) {
                    renderer.close()
                    runCatching { pfd.close() }
                    throw IllegalStateException("This PDF document has no pages.")
                }

                fileDescriptor = pfd
                pdfRenderer = renderer
                currentUri = uri

                val title = queryDisplayName(uri)
                val thumbPath = renderAndSaveThumbnailLocked(renderer, uri.toString())

                OpenedPdfMetadata(
                    uri = uri,
                    title = title,
                    pageCount = renderer.pageCount,
                    thumbnailPath = thumbPath
                )
            }
        }
    }

    suspend fun renderPage(
        pageIndex: Int,
        viewportWidthPx: Int,
        viewportHeightPx: Int,
        zoomMode: ZoomMode
    ): Bitmap? = withContext(Dispatchers.IO) {
        if (viewportWidthPx <= 0 || viewportHeightPx <= 0) return@withContext null
        val cacheKey = buildCacheKey(pageIndex, viewportWidthPx, viewportHeightPx, zoomMode)
        pageCache.get(cacheKey)?.let { cached ->
            if (!cached.isRecycled) return@withContext cached
        }

        renderMutex.withLock {
            pageCache.get(cacheKey)?.let { cached ->
                if (!cached.isRecycled) return@withLock cached
            }
            val renderer = pdfRenderer ?: return@withLock null
            if (pageIndex < 0 || pageIndex >= renderer.pageCount) return@withLock null

            runCatching {
                renderer.openPage(pageIndex).use { page ->
                    val (targetW, targetH) = computeTargetSize(
                        pageWidth = page.width,
                        pageHeight = page.height,
                        viewportWidthPx = viewportWidthPx,
                        viewportHeightPx = viewportHeightPx,
                        zoomMode = zoomMode
                    )
                    val bitmap = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
                    val canvas = Canvas(bitmap)
                    canvas.drawColor(Color.WHITE)
                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    pageCache.put(cacheKey, bitmap)
                    bitmap
                }
            }.getOrNull()
        }
    }

    suspend fun prefetchPage(
        pageIndex: Int,
        viewportWidthPx: Int,
        viewportHeightPx: Int,
        zoomMode: ZoomMode
    ) {
        renderPage(pageIndex, viewportWidthPx, viewportHeightPx, zoomMode)
    }

    suspend fun close() = withContext(Dispatchers.IO) {
        renderMutex.withLock {
            closeLocked()
        }
    }

    private fun closeLocked() {
        pageCache.evictAll()
        runCatching { pdfRenderer?.close() }
        runCatching { fileDescriptor?.close() }
        pdfRenderer = null
        fileDescriptor = null
        currentUri = null
    }

    private fun computeTargetSize(
        pageWidth: Int,
        pageHeight: Int,
        viewportWidthPx: Int,
        viewportHeightPx: Int,
        zoomMode: ZoomMode
    ): Pair<Int, Int> {
        val safePageW = pageWidth.coerceAtLeast(1).toFloat()
        val safePageH = pageHeight.coerceAtLeast(1).toFloat()
        val aspect = safePageW / safePageH

        val (rawW, rawH) = when (zoomMode) {
            ZoomMode.FIT_PAGE -> {
                val scaleX = viewportWidthPx / safePageW
                val scaleY = viewportHeightPx / safePageH
                val fitScale = min(scaleX, scaleY)
                (safePageW * fitScale) to (safePageH * fitScale)
            }
            ZoomMode.FIT_WIDTH -> {
                val w = viewportWidthPx.toFloat()
                w to (w / aspect)
            }
            ZoomMode.ZOOM_125, ZoomMode.ZOOM_150, ZoomMode.ZOOM_200 -> {
                val w = viewportWidthPx * zoomMode.scaleMultiplier
                w to (w / aspect)
            }
        }

        // Guard against OOM on memory-constrained Smart TVs while preserving razor-sharp clarity
        var finalW = rawW.coerceAtLeast(1f)
        var finalH = rawH.coerceAtLeast(1f)

        val maxDim = MAX_BITMAP_DIMENSION.toFloat()
        if (finalW > maxDim || finalH > maxDim) {
            val dimScale = min(maxDim / finalW, maxDim / finalH)
            finalW *= dimScale
            finalH *= dimScale
        }

        val pixelCount = finalW * finalH
        if (pixelCount > MAX_BITMAP_PIXELS) {
            val areaScale = sqrt(MAX_BITMAP_PIXELS / pixelCount)
            finalW *= areaScale
            finalH *= areaScale
        }

        return finalW.roundToInt().coerceAtLeast(1) to finalH.roundToInt().coerceAtLeast(1)
    }

    private fun renderAndSaveThumbnailLocked(renderer: PdfRenderer, uriString: String): String? {
        return runCatching {
            val thumbsDir = File(context.filesDir, THUMBNAIL_DIR).apply { mkdirs() }
            val thumbFile = File(thumbsDir, "${sha256Short(uriString)}.jpg")

            renderer.openPage(0).use { page ->
                val safeW = page.width.coerceAtLeast(1).toFloat()
                val safeH = page.height.coerceAtLeast(1).toFloat()
                val scale = min(THUMB_MAX_WIDTH / safeW, THUMB_MAX_HEIGHT / safeH)
                val targetW = (safeW * scale).roundToInt().coerceAtLeast(120)
                val targetH = (safeH * scale).roundToInt().coerceAtLeast(160)

                val bitmap = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
                try {
                    Canvas(bitmap).drawColor(Color.WHITE)
                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    FileOutputStream(thumbFile).use { out ->
                        bitmap.compress(Bitmap.CompressFormat.JPEG, 86, out)
                    }
                } finally {
                    bitmap.recycle()
                }
            }
            thumbFile.absolutePath
        }.getOrNull()
    }

    private fun queryDisplayName(uri: Uri): String {
        runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        val name = cursor.getString(idx)
                        if (!name.isNullOrBlank()) {
                            return name.removeSuffix(".pdf").removeSuffix(".PDF")
                        }
                    }
                }
            }
        }
        val fallback = uri.lastPathSegment?.substringAfterLast('/')?.substringAfterLast(':')
        return fallback
            ?.removeSuffix(".pdf")
            ?.removeSuffix(".PDF")
            ?.ifBlank { null }
            ?: "PDF Document"
    }

    private fun buildCacheKey(
        pageIndex: Int,
        viewportWidthPx: Int,
        viewportHeightPx: Int,
        zoomMode: ZoomMode
    ): String {
        val uriPart = currentUri?.toString().orEmpty()
        return "$uriPart#$pageIndex#${viewportWidthPx}x${viewportHeightPx}#${zoomMode.name}"
    }

    private fun sha256Short(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return digest.take(12).joinToString("") { "%02x".format(it) }
    }

    companion object {
        private const val THUMBNAIL_DIR = "pdf_thumbs"
        private const val THUMB_MAX_WIDTH = 420f
        private const val THUMB_MAX_HEIGHT = 580f
        private const val MAX_BITMAP_DIMENSION = 3840
        private const val MAX_BITMAP_PIXELS = 9_500_000f
    }
}
