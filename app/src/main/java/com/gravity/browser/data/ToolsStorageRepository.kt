package com.gravity.browser.data

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.graphics.pdf.PdfDocument
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.os.storage.StorageManager
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.webkit.CookieManager
import android.webkit.MimeTypeMap
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewDatabase
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.NumberFormat
import java.util.Locale
import java.util.concurrent.TimeUnit
import java.util.zip.ZipInputStream

enum class ToolsFileCategory(val label: String) {
    IMAGES("Images"),
    VIDEOS("Videos"),
    STICKERS("Stickers"),
    DOCUMENTS("Documents"),
    AUDIO("Audio"),
    GIFS("Gifs"),
    VOICE_NOTES("Voice notes"),
    DATABASE("Database")
}

enum class StatusMediaType {
    IMAGE,
    VIDEO,
    AUDIO
}

@Immutable
data class StatusMediaItem(
    val id: String,
    val uri: Uri,
    val name: String,
    val mimeType: String,
    val sizeBytes: Long,
    val lastModifiedMs: Long,
    val mediaType: StatusMediaType,
    val isSaved: Boolean = false
)

@Immutable
data class ScannedWhatsAppFile(
    val id: String,
    val uri: Uri,
    val name: String,
    val relativePath: String,
    val mimeType: String,
    val sizeBytes: Long,
    val lastModifiedMs: Long,
    val category: ToolsFileCategory,
    val isLocalFile: Boolean = false
)

@Immutable
data class WebCacheBreakdown(
    val cachedVideosBytes: Long = 0L,
    val cachedImagesBytes: Long = 0L,
    val systemDataBytes: Long = 0L,
    val siteDataBytes: Long = 0L
) {
    val totalBytes: Long
        get() = cachedVideosBytes + cachedImagesBytes + systemDataBytes + siteDataBytes
}

@Immutable
data class LargeFilesScanResult(
    val allLargeFiles: List<ScannedWhatsAppFile> = emptyList(),
    val largeMediaFiles: List<ScannedWhatsAppFile> = emptyList(),
    val hasConnectedStorageFolder: Boolean = false
) {
    val totalLargeBytes: Long
        get() = allLargeFiles.sumOf { it.sizeBytes }

    val totalLargeMediaBytes: Long
        get() = largeMediaFiles.sumOf { it.sizeBytes }
}

enum class VideoCleanBucket(val label: String) {
    CAMERA("Camera videos"),
    WHATSAPP("WhatsApp videos"),
    INSTAGRAM("Instagram videos"),
    GRAVITY("Gravity videos"),
    SCREEN_RECORDINGS("Screen recordings"),
    OTHER("Other videos")
}

@Immutable
data class VideoCleanScanResult(
    val videosByBucket: Map<VideoCleanBucket, List<ScannedWhatsAppFile>> = emptyMap(),
    val hasConnectedFolder: Boolean = false
) {
    val allVideos: List<ScannedWhatsAppFile>
        get() = videosByBucket.values.flatten()

    val totalBytes: Long
        get() = allVideos.sumOf { it.sizeBytes }

    fun filesFor(bucket: VideoCleanBucket): List<ScannedWhatsAppFile> =
        videosByBucket[bucket].orEmpty()

    fun bytesFor(bucket: VideoCleanBucket): Long =
        filesFor(bucket).sumOf { it.sizeBytes }
}

@Immutable
data class MediaAlbumGroup(
    val name: String,
    val files: List<ScannedWhatsAppFile>
) {
    val totalBytes: Long
        get() = files.sumOf { it.sizeBytes }

    val coverFile: ScannedWhatsAppFile?
        get() = files.firstOrNull()
}

@Immutable
data class ApkArchiveSummary(
    val appLabel: String?,
    val packageName: String?,
    val versionName: String?,
    val iconBitmap: Bitmap?
)

@Immutable
data class ZipEntrySummary(
    val path: String,
    val sizeBytes: Long,
    val isDirectory: Boolean
)

@Immutable
data class StorageVolumeInfo(
    val id: String,
    val label: String,
    val isPrimary: Boolean,
    val availableBytes: Long,
    val totalBytes: Long,
    val rootDirectoryPath: String?,
    val connectedTreeUri: Uri? = null
)

@Immutable
data class StorageBrowseEntry(
    val id: String,
    val name: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val lastModifiedMs: Long,
    val mimeType: String,
    val uri: Uri,
    val isLocalFile: Boolean,
    val localPath: String? = null,
    val treeUri: Uri? = null,
    val documentId: String? = null,
    val childCount: Int? = null
)

@Immutable
data class ToolsStorageSnapshot(
    val statusFolderUri: String? = null,
    val whatsAppFolderUri: String? = null,
    val recentStatuses: List<StatusMediaItem> = emptyList(),
    val savedStatuses: List<StatusMediaItem> = emptyList(),
    val whatsAppFiles: List<ScannedWhatsAppFile> = emptyList(),
    val downloadsCount: Int = 0,
    val musicCount: Int = 0,
    val videosCount: Int = 0,
    val documentsCount: Int = 0,
    val imagesCount: Int = 0,
    val appsCount: Int = 0,
    val zipsCount: Int = 0,
    val pagesCount: Int = 0,
    val instagramCount: Int = 0,
    val othersCount: Int = 0,
    val storageCount: Int = 0,
    val largeFilesBytes: Long = 0L,
    val videosBytes: Long = 0L,
    val junkBytes: Long = 0L,
    val webCacheBytes: Long = 0L,
    val latestAudio: ScannedWhatsAppFile? = null,
    val isScanning: Boolean = false,
    val scanProgress: Int = 0
) {
    val unsavedStatuses: List<StatusMediaItem>
        get() = recentStatuses.filter { !it.isSaved }

    val totalWhatsAppBytes: Long
        get() = whatsAppFiles.sumOf { it.sizeBytes }

    val oldImages: List<ScannedWhatsAppFile>
        get() {
            val cutoff = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(30)
            return whatsAppFiles.filter {
                it.category == ToolsFileCategory.IMAGES && it.lastModifiedMs in 1..cutoff
            }.sortedByDescending { it.lastModifiedMs }
        }

    val oldDocuments: List<ScannedWhatsAppFile>
        get() {
            val cutoff = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(30)
            return whatsAppFiles.filter {
                it.category == ToolsFileCategory.DOCUMENTS && it.lastModifiedMs in 1..cutoff
            }.sortedByDescending { it.sizeBytes }
        }

    fun filesForCategory(category: ToolsFileCategory): List<ScannedWhatsAppFile> =
        whatsAppFiles.filter { it.category == category }
            .sortedByDescending { it.lastModifiedMs }

    fun bytesForCategory(category: ToolsFileCategory): Long =
        whatsAppFiles.asSequence()
            .filter { it.category == category }
            .sumOf { it.sizeBytes }
}

/**
 * Play-policy-compliant storage repository for Tools, Status Saver, and WhatsApp Cleanup.
 * Uses Storage Access Framework (OpenDocumentTree) with persistable URI grants, app-local
 * saved statuses, MediaStore inserts on API 29+, and real cache/WebView cache calculation.
 */
class ToolsStorageRepository(private val context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val savedStatusDir: File
        get() = File(context.filesDir, "saved_statuses").apply { mkdirs() }

    private var mediaPlayer: MediaPlayer? = null
    var currentPlayingUri: String? = null
        private set

    fun getStatusFolderUri(): String? = prefs.getString(KEY_STATUS_FOLDER_URI, null)

    fun getWhatsAppFolderUri(): String? = prefs.getString(KEY_WHATSAPP_FOLDER_URI, null)

    fun getLargeFilesFolderUri(): String? = prefs.getString(KEY_LARGE_FILES_FOLDER_URI, null)

    fun persistLargeFilesFolder(uri: Uri) {
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        runCatching {
            context.contentResolver.takePersistableUriPermission(uri, flags)
        }.onFailure {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
        }
        prefs.edit().putString(KEY_LARGE_FILES_FOLDER_URI, uri.toString()).apply()
    }

    fun persistMediaFolder(uri: Uri) {
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        runCatching {
            context.contentResolver.takePersistableUriPermission(uri, flags)
        }.onFailure {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
        }
        val existing = prefs.getStringSet(KEY_MEDIA_FOLDER_URIS, emptySet()).orEmpty().toMutableSet()
        existing.add(uri.toString())
        prefs.edit().putStringSet(KEY_MEDIA_FOLDER_URIS, existing).apply()
    }

    fun importMediaUris(uris: List<Uri>, isVideo: Boolean) {
        if (uris.isEmpty()) return
        val key = if (isVideo) KEY_IMPORTED_VIDEO_URIS else KEY_IMPORTED_IMAGE_URIS
        val existing = prefs.getStringSet(key, emptySet()).orEmpty().toMutableSet()
        for (uri in uris) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            existing.add(uri.toString())
        }
        prefs.edit().putStringSet(key, existing).apply()
    }

    suspend fun scanAllDeviceVideos(): List<ScannedWhatsAppFile> = withContext(Dispatchers.IO) {
        val videoExts = setOf("mp4", "mkv", "mov", "avi", "webm", "3gp", "m4v", "ts")
        val collected = mutableListOf<ScannedWhatsAppFile>()

        // 1. All connected SAF folders (Media, Large Files, WhatsApp)
        val folderUris = buildSet {
            addAll(prefs.getStringSet(KEY_MEDIA_FOLDER_URIS, emptySet()).orEmpty())
            getLargeFilesFolderUri()?.let { add(it) }
            getWhatsAppFolderUri()?.let { add(it) }
        }
        for (uriStr in folderUris) {
            val scanned = scanWhatsAppTree(Uri.parse(uriStr), onProgress = null)
            collected.addAll(
                scanned.filter { file ->
                    val ext = file.name.substringAfterLast('.', "").lowercase(Locale.ROOT)
                    file.category == ToolsFileCategory.VIDEOS ||
                        file.mimeType.startsWith("video/") ||
                        ext in videoExts
                }
            )
        }

        // 2. App-owned local directories (Movies, Downloads, Saved statuses)
        val localDirs = listOfNotNull(
            context.getExternalFilesDir(Environment.DIRECTORY_MOVIES) to "Camera",
            context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) to "Download",
            savedStatusDir to "WhatsApp"
        )
        for ((dir, albumLabel) in localDirs) {
            if (dir == null || !dir.exists()) continue
            dir.walkTopDown().filter { it.isFile && !it.name.startsWith(".") }.forEach { file ->
                val ext = file.name.substringAfterLast('.', "").lowercase(Locale.ROOT)
                val mime = guessMimeType(file.name)
                if (mime.startsWith("video/") || ext in videoExts) {
                    collected.add(
                        ScannedWhatsAppFile(
                            id = "local_vid_${file.absolutePath}",
                            uri = Uri.fromFile(file),
                            name = file.name,
                            relativePath = albumLabel,
                            mimeType = if (mime.startsWith("video/")) mime else "video/$ext",
                            sizeBytes = file.length(),
                            lastModifiedMs = file.lastModified(),
                            category = ToolsFileCategory.VIDEOS,
                            isLocalFile = true
                        )
                    )
                }
            }
        }

        // 3. Videos imported via zero-permission Android Photo Picker
        val imported = prefs.getStringSet(KEY_IMPORTED_VIDEO_URIS, emptySet()).orEmpty()
        for (uriStr in imported) {
            querySingleMediaUri(Uri.parse(uriStr), isVideo = true)?.let { collected.add(it) }
        }

        collected.distinctBy { it.uri.toString() }.sortedByDescending { it.lastModifiedMs }
    }

    suspend fun scanAllDeviceImages(): List<ScannedWhatsAppFile> = withContext(Dispatchers.IO) {
        val imageExts = setOf("jpg", "jpeg", "png", "webp", "heic", "heif", "bmp", "gif")
        val collected = mutableListOf<ScannedWhatsAppFile>()

        // 1. All connected SAF folders
        val folderUris = buildSet {
            addAll(prefs.getStringSet(KEY_MEDIA_FOLDER_URIS, emptySet()).orEmpty())
            getLargeFilesFolderUri()?.let { add(it) }
            getWhatsAppFolderUri()?.let { add(it) }
        }
        for (uriStr in folderUris) {
            val scanned = scanWhatsAppTree(Uri.parse(uriStr), onProgress = null)
            collected.addAll(
                scanned.filter { file ->
                    val ext = file.name.substringAfterLast('.', "").lowercase(Locale.ROOT)
                    file.category == ToolsFileCategory.IMAGES ||
                        file.mimeType.startsWith("image/") ||
                        ext in imageExts
                }
            )
        }

        // 2. App-owned local directories (Pictures, Downloads, Saved statuses)
        val localDirs = listOfNotNull(
            context.getExternalFilesDir(Environment.DIRECTORY_PICTURES) to "Camera",
            context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) to "Download",
            savedStatusDir to "WhatsApp"
        )
        for ((dir, albumLabel) in localDirs) {
            if (dir == null || !dir.exists()) continue
            dir.walkTopDown().filter { it.isFile && !it.name.startsWith(".") }.forEach { file ->
                val ext = file.name.substringAfterLast('.', "").lowercase(Locale.ROOT)
                val mime = guessMimeType(file.name)
                if (mime.startsWith("image/") || ext in imageExts) {
                    collected.add(
                        ScannedWhatsAppFile(
                            id = "local_img_${file.absolutePath}",
                            uri = Uri.fromFile(file),
                            name = file.name,
                            relativePath = albumLabel,
                            mimeType = if (mime.startsWith("image/")) mime else "image/$ext",
                            sizeBytes = file.length(),
                            lastModifiedMs = file.lastModified(),
                            category = ToolsFileCategory.IMAGES,
                            isLocalFile = true
                        )
                    )
                }
            }
        }

        // 3. Images imported via zero-permission Android Photo Picker
        val imported = prefs.getStringSet(KEY_IMPORTED_IMAGE_URIS, emptySet()).orEmpty()
        for (uriStr in imported) {
            querySingleMediaUri(Uri.parse(uriStr), isVideo = false)?.let { collected.add(it) }
        }

        collected.distinctBy { it.uri.toString() }.sortedByDescending { it.lastModifiedMs }
    }

    private fun querySingleMediaUri(uri: Uri, isVideo: Boolean): ScannedWhatsAppFile? {
        return runCatching {
            val projection = arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE)
            context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
                if (!cursor.moveToFirst()) return@use null
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                val name = (if (nameIdx >= 0) cursor.getString(nameIdx) else null)
                    ?: if (isVideo) "Video.mp4" else "Image.jpg"
                val size = if (sizeIdx >= 0) cursor.getLong(sizeIdx) else 0L
                val mime = context.contentResolver.getType(uri)
                    ?: if (isVideo) "video/mp4" else "image/jpeg"
                ScannedWhatsAppFile(
                    id = "picked_${uri}",
                    uri = uri,
                    name = name,
                    relativePath = if (isVideo) "Picked videos" else "Picked images",
                    mimeType = mime,
                    sizeBytes = size,
                    lastModifiedMs = System.currentTimeMillis(),
                    category = if (isVideo) ToolsFileCategory.VIDEOS else ToolsFileCategory.IMAGES,
                    isLocalFile = false
                )
            }
        }.getOrNull()
    }

    suspend fun extractVideoDurationMs(uri: Uri): Long = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
        } catch (_: Throwable) {
            0L
        } finally {
            runCatching { retriever.release() }
        }
    }

    /**
     * Converts selected images into a real native Android PDF using android.graphics.pdf.PdfDocument.
     * Saves into MediaStore Downloads on Android 10+ (zero permissions required) or app Documents dir.
     */
    suspend fun convertImagesToPdf(
        imageUris: List<Uri>,
        pdfBaseName: String
    ): Pair<Uri, String>? = withContext(Dispatchers.IO) {
        if (imageUris.isEmpty()) return@withContext null
        val safeName = pdfBaseName.trim()
            .replace(Regex("[^a-zA-Z0-9._ -]"), "_")
            .ifBlank { "Images_${System.currentTimeMillis() / 1000}" }
            .let { if (it.endsWith(".pdf", ignoreCase = true)) it else "$it.pdf" }

        val pdfDocument = PdfDocument()
        val pageWidth = 595 // A4 points at 72 dpi
        val pageHeight = 842
        val margin = 24
        var pagesWritten = 0

        try {
            imageUris.forEachIndexed { idx, uri ->
                val bmp = decodeScaledBitmapForPdf(uri, maxDim = 1600) ?: return@forEachIndexed
                val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, idx + 1).create()
                val page = pdfDocument.startPage(pageInfo)
                val canvas: Canvas = page.canvas
                canvas.drawColor(AndroidColor.WHITE)

                val availW = (pageWidth - margin * 2).toFloat()
                val availH = (pageHeight - margin * 2).toFloat()
                val scale = minOf(availW / bmp.width.toFloat(), availH / bmp.height.toFloat())
                val drawW = (bmp.width * scale).toInt()
                val drawH = (bmp.height * scale).toInt()
                val left = (pageWidth - drawW) / 2
                val top = (pageHeight - drawH) / 2

                val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
                canvas.drawBitmap(bmp, null, Rect(left, top, left + drawW, top + drawH), paint)
                pdfDocument.finishPage(page)
                bmp.recycle()
                pagesWritten++
            }

            if (pagesWritten == 0) return@withContext null

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, safeName)
                    put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/QuickBrowse")
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
                val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                if (uri != null) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        pdfDocument.writeTo(out)
                    }
                    values.clear()
                    values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                    context.contentResolver.update(uri, values, null, null)
                    return@withContext uri to safeName
                }
            }

            val docsDir = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS)
                ?: File(context.filesDir, "pdfs").apply { mkdirs() }
            val outFile = File(docsDir, safeName)
            FileOutputStream(outFile).use { out ->
                pdfDocument.writeTo(out)
            }
            Uri.fromFile(outFile) to safeName
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { pdfDocument.close() }
        }
    }

    private fun decodeScaledBitmapForPdf(uri: Uri, maxDim: Int): Bitmap? {
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            var sample = 1
            while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, opts)
            }
        }.getOrNull()
    }

    fun importDocumentUris(uris: List<Uri>, isApk: Boolean) {
        if (uris.isEmpty()) return
        val key = if (isApk) KEY_IMPORTED_APK_URIS else KEY_IMPORTED_ZIP_URIS
        val existing = prefs.getStringSet(key, emptySet()).orEmpty().toMutableSet()
        val rwFlags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        for (uri in uris) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, rwFlags)
            }.onFailure {
                runCatching {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                }
            }
            existing.add(uri.toString())
        }
        prefs.edit().putStringSet(key, existing).apply()
    }

    fun removeImportedDocumentUri(uri: Uri) {
        val target = uri.toString()
        listOf(
            KEY_IMPORTED_APK_URIS,
            KEY_IMPORTED_ZIP_URIS,
            KEY_IMPORTED_PAGE_URIS,
            KEY_IMPORTED_OTHER_URIS,
            KEY_IMPORTED_INSTA_IMAGE_URIS,
            KEY_IMPORTED_INSTA_VIDEO_URIS
        ).forEach { key ->
            val current = prefs.getStringSet(key, emptySet()).orEmpty()
            if (target in current) {
                prefs.edit().putStringSet(key, current - target).apply()
            }
        }
    }

    fun importPagesUris(uris: List<Uri>) = importIntoKey(uris, KEY_IMPORTED_PAGE_URIS)
    fun importOthersUris(uris: List<Uri>) = importIntoKey(uris, KEY_IMPORTED_OTHER_URIS)
    fun importInstagramUris(uris: List<Uri>, isVideo: Boolean) =
        importIntoKey(uris, if (isVideo) KEY_IMPORTED_INSTA_VIDEO_URIS else KEY_IMPORTED_INSTA_IMAGE_URIS)

    private fun importIntoKey(uris: List<Uri>, key: String) {
        if (uris.isEmpty()) return
        val existing = prefs.getStringSet(key, emptySet()).orEmpty().toMutableSet()
        val rwFlags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        for (uri in uris) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, rwFlags)
            }.onFailure {
                runCatching {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                }
            }
            existing.add(uri.toString())
        }
        prefs.edit().putStringSet(key, existing).apply()
    }

    suspend fun scanAllDeviceApks(): List<ScannedWhatsAppFile> = withContext(Dispatchers.IO) {
        val apkExts = setOf("apk", "apks", "xapk", "aab")
        scanByExtensions(apkExts, isApk = true)
    }

    suspend fun scanAllDeviceZips(): List<ScannedWhatsAppFile> = withContext(Dispatchers.IO) {
        val zipExts = setOf("zip", "rar", "7z", "tar", "gz", "tgz", "bz2")
        scanByExtensions(zipExts, isApk = false)
    }

    private suspend fun scanByExtensions(
        exts: Set<String>,
        isApk: Boolean
    ): List<ScannedWhatsAppFile> = withContext(Dispatchers.IO) {
        val collected = mutableListOf<ScannedWhatsAppFile>()

        // 1. All connected SAF folders (Media, Large Files, WhatsApp)
        val folderUris = buildSet {
            addAll(prefs.getStringSet(KEY_MEDIA_FOLDER_URIS, emptySet()).orEmpty())
            getLargeFilesFolderUri()?.let { add(it) }
            getWhatsAppFolderUri()?.let { add(it) }
        }
        for (uriStr in folderUris) {
            val scanned = scanWhatsAppTree(Uri.parse(uriStr), onProgress = null)
            collected.addAll(
                scanned.filter { file ->
                    val ext = file.name.substringAfterLast('.', "").lowercase(Locale.ROOT)
                    ext in exts || (isApk && file.mimeType.equals("application/vnd.android.package-archive", true))
                }
            )
        }

        // 2. App-owned local directories (Downloads, Documents)
        val localDirs = listOf(
            context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) to "Download",
            context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS) to "Documents"
        )
        for ((dir, label) in localDirs) {
            if (dir == null || !dir.exists()) continue
            dir.walkTopDown().filter { it.isFile && !it.name.startsWith(".") }.forEach { file ->
                val ext = file.name.substringAfterLast('.', "").lowercase(Locale.ROOT)
                if (ext in exts) {
                    val mime = if (isApk) {
                        "application/vnd.android.package-archive"
                    } else {
                        guessMimeType(file.name).ifBlank { "application/zip" }
                    }
                    collected.add(
                        ScannedWhatsAppFile(
                            id = "local_${if (isApk) "apk" else "zip"}_${file.absolutePath}",
                            uri = Uri.fromFile(file),
                            name = file.name,
                            relativePath = label,
                            mimeType = mime,
                            sizeBytes = file.length(),
                            lastModifiedMs = file.lastModified(),
                            category = ToolsFileCategory.DOCUMENTS,
                            isLocalFile = true
                        )
                    )
                }
            }
        }

        // 3. Files imported via zero-permission SAF document picker
        val key = if (isApk) KEY_IMPORTED_APK_URIS else KEY_IMPORTED_ZIP_URIS
        val imported = prefs.getStringSet(key, emptySet()).orEmpty()
        for (uriStr in imported) {
            querySingleDocumentUri(Uri.parse(uriStr), isApk = isApk)?.let { doc ->
                val ext = doc.name.substringAfterLast('.', "").lowercase(Locale.ROOT)
                if (ext in exts || isApk && doc.mimeType.contains("package-archive", true) || !isApk && doc.mimeType.contains("zip", true)) {
                    collected.add(doc)
                }
            }
        }

        collected.distinctBy { it.uri.toString() }.sortedByDescending { it.lastModifiedMs }
    }

    private fun querySingleDocumentUri(uri: Uri, isApk: Boolean): ScannedWhatsAppFile? {
        return runCatching {
            val projection = arrayOf(
                OpenableColumns.DISPLAY_NAME,
                OpenableColumns.SIZE,
                DocumentsContract.Document.COLUMN_LAST_MODIFIED
            )
            context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
                if (!cursor.moveToFirst()) return@use null
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                val modIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)
                val name = (if (nameIdx >= 0) cursor.getString(nameIdx) else null)
                    ?: if (isApk) "App.apk" else "Archive.zip"
                val size = if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) cursor.getLong(sizeIdx) else 0L
                val modified = if (modIdx >= 0 && !cursor.isNull(modIdx)) cursor.getLong(modIdx) else System.currentTimeMillis()
                val mime = context.contentResolver.getType(uri)
                    ?: if (isApk) "application/vnd.android.package-archive" else "application/zip"
                ScannedWhatsAppFile(
                    id = "picked_doc_${uri}",
                    uri = uri,
                    name = name,
                    relativePath = "Imported",
                    mimeType = mime,
                    sizeBytes = size,
                    lastModifiedMs = modified,
                    category = ToolsFileCategory.DOCUMENTS,
                    isLocalFile = false
                )
            }
        }.getOrNull()
    }

    suspend fun moveFileToTreeFolder(
        file: ScannedWhatsAppFile,
        destTreeUri: Uri
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            persistMediaFolder(destTreeUri)
            val treeDocId = DocumentsContract.getTreeDocumentId(destTreeUri)
            val parentDocUri = DocumentsContract.buildDocumentUriUsingTree(destTreeUri, treeDocId)
            val mime = file.mimeType.ifBlank { guessMimeType(file.name) }
            val createdUri = DocumentsContract.createDocument(
                context.contentResolver,
                parentDocUri,
                mime,
                file.name
            ) ?: return@withContext false

            val copied = context.contentResolver.openInputStream(file.uri)?.use { input ->
                context.contentResolver.openOutputStream(createdUri)?.use { output ->
                    input.copyTo(output, bufferSize = 16 * 1024)
                    output.flush()
                    true
                } ?: false
            } ?: false

            if (!copied) {
                runCatching { DocumentsContract.deleteDocument(context.contentResolver, createdUri) }
                return@withContext false
            }

            // Delete source file after verified copy
            if (file.isLocalFile) {
                file.uri.path?.let { runCatching { File(it).delete() } }
            } else {
                runCatching { DocumentsContract.deleteDocument(context.contentResolver, file.uri) }
            }
            removeImportedDocumentUri(file.uri)
            true
        } catch (_: Throwable) {
            false
        }
    }

    suspend fun inspectApkArchiveInfo(
        uri: Uri,
        isLocalFile: Boolean
    ): ApkArchiveSummary = withContext(Dispatchers.IO) {
        var tempCopy: File? = null
        try {
            val apkPath = if (isLocalFile && !uri.path.isNullOrBlank()) {
                uri.path!!
            } else {
                val inspectDir = File(context.cacheDir, "apk_inspect").apply { mkdirs() }
                val tmp = File(inspectDir, "apk_${uri.toString().hashCode().toUInt()}.apk")
                val copied = context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(tmp).use { output ->
                        input.copyTo(output, bufferSize = 16 * 1024)
                        true
                    }
                } ?: false
                if (!copied || tmp.length() == 0L) {
                    tmp.delete()
                    return@withContext ApkArchiveSummary(null, null, null, null)
                }
                tempCopy = tmp
                tmp.absolutePath
            }

            val pm = context.packageManager
            @Suppress("DEPRECATION")
            val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageArchiveInfo(apkPath, PackageManager.PackageInfoFlags.of(0L))
            } else {
                pm.getPackageArchiveInfo(apkPath, 0)
            } ?: return@withContext ApkArchiveSummary(null, null, null, null)

            val appInfo = pkgInfo.applicationInfo?.apply {
                sourceDir = apkPath
                publicSourceDir = apkPath
            }
            val appLabel = runCatching { appInfo?.loadLabel(pm)?.toString() }.getOrNull()
            val iconDrawable = runCatching { appInfo?.loadIcon(pm) }.getOrNull()
            val iconBitmap = iconDrawable?.let { drawableToBitmap(it, sizePx = 144) }

            ApkArchiveSummary(
                appLabel = appLabel,
                packageName = pkgInfo.packageName,
                versionName = pkgInfo.versionName,
                iconBitmap = iconBitmap
            )
        } catch (_: Throwable) {
            ApkArchiveSummary(null, null, null, null)
        } finally {
            runCatching { tempCopy?.delete() }
        }
    }

    private fun drawableToBitmap(drawable: Drawable, sizePx: Int): Bitmap? {
        return runCatching {
            if (drawable is BitmapDrawable && drawable.bitmap != null) {
                return@runCatching drawable.bitmap
            }
            val width = drawable.intrinsicWidth.takeIf { it > 0 }?.coerceAtMost(sizePx) ?: sizePx
            val height = drawable.intrinsicHeight.takeIf { it > 0 }?.coerceAtMost(sizePx) ?: sizePx
            val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            drawable.setBounds(0, 0, canvas.width, canvas.height)
            drawable.draw(canvas)
            bmp
        }.getOrNull()
    }

    suspend fun inspectZipEntries(uri: Uri): List<ZipEntrySummary> = withContext(Dispatchers.IO) {
        val entries = mutableListOf<ZipEntrySummary>()
        runCatching {
            context.contentResolver.openInputStream(uri)?.use { raw ->
                ZipInputStream(raw.buffered()).use { zis ->
                    var entry = zis.nextEntry
                    while (entry != null && entries.size < 400) {
                        val safePath = entry.name.trimStart('/')
                        if (safePath.isNotEmpty() && !safePath.contains("..")) {
                            entries.add(
                                ZipEntrySummary(
                                    path = safePath,
                                    sizeBytes = entry.size.coerceAtLeast(0L),
                                    isDirectory = entry.isDirectory
                                )
                            )
                        }
                        zis.closeEntry()
                        entry = zis.nextEntry
                    }
                }
            }
        }
        entries
    }

    suspend fun extractZipToTreeFolder(
        zipUri: Uri,
        destTreeUri: Uri,
        archiveName: String
    ): Int = withContext(Dispatchers.IO) {
        try {
            persistMediaFolder(destTreeUri)
            val treeDocId = DocumentsContract.getTreeDocumentId(destTreeUri)
            val rootParentUri = DocumentsContract.buildDocumentUriUsingTree(destTreeUri, treeDocId)
            val baseFolderName = archiveName
                .substringBeforeLast('.')
                .replace(Regex("[^a-zA-Z0-9._ -]"), "_")
                .trim()
                .ifBlank { "Extracted_Archive" }

            val extractRootUri = DocumentsContract.createDocument(
                context.contentResolver,
                rootParentUri,
                DocumentsContract.Document.MIME_TYPE_DIR,
                baseFolderName
            ) ?: return@withContext 0

            val createdDirs = HashMap<String, Uri>()
            createdDirs[""] = extractRootUri

            fun ensureDir(relDir: String): Uri? {
                val normalized = relDir.trim('/').replace('\\', '/')
                if (normalized.isEmpty()) return extractRootUri
                createdDirs[normalized]?.let { return it }
                val parentPath = normalized.substringBeforeLast('/', "")
                val dirName = normalized.substringAfterLast('/')
                if (dirName.isBlank() || dirName == "." || dirName == "..") return null
                val parentUri = ensureDir(parentPath) ?: return null
                val newDirUri = DocumentsContract.createDocument(
                    context.contentResolver,
                    parentUri,
                    DocumentsContract.Document.MIME_TYPE_DIR,
                    dirName
                ) ?: return null
                createdDirs[normalized] = newDirUri
                return newDirUri
            }

            var extractedCount = 0
            context.contentResolver.openInputStream(zipUri)?.use { raw ->
                ZipInputStream(raw.buffered()).use { zis ->
                    var entry = zis.nextEntry
                    while (entry != null) {
                        val rawName = entry.name.replace('\\', '/')
                        // Zip Slip path traversal guard
                        val segments = rawName.split('/').filter { it.isNotEmpty() }
                        val hasUnsafeSegment = rawName.startsWith("/") ||
                            segments.any { it == ".." || it == "." }

                        if (!hasUnsafeSegment && segments.isNotEmpty()) {
                            if (entry.isDirectory) {
                                ensureDir(segments.joinToString("/"))
                            } else {
                                val fileName = segments.last()
                                val parentRel = segments.dropLast(1).joinToString("/")
                                val targetDirUri = ensureDir(parentRel)
                                if (targetDirUri != null) {
                                    val mime = guessMimeType(fileName)
                                    val outUri = DocumentsContract.createDocument(
                                        context.contentResolver,
                                        targetDirUri,
                                        mime,
                                        fileName
                                    )
                                    if (outUri != null) {
                                        context.contentResolver.openOutputStream(outUri)?.use { out ->
                                            zis.copyTo(out, bufferSize = 16 * 1024)
                                            out.flush()
                                        }
                                        extractedCount++
                                    }
                                }
                            }
                        }
                        zis.closeEntry()
                        entry = zis.nextEntry
                    }
                }
            }
            extractedCount
        } catch (_: Throwable) {
            0
        }
    }

    suspend fun scanAllDevicePages(): List<ScannedWhatsAppFile> = withContext(Dispatchers.IO) {
        val pageExts = setOf("html", "htm", "mht", "mhtml", "xhtml")
        val collected = mutableListOf<ScannedWhatsAppFile>()

        val folderUris = buildSet {
            addAll(prefs.getStringSet(KEY_MEDIA_FOLDER_URIS, emptySet()).orEmpty())
            getLargeFilesFolderUri()?.let { add(it) }
            getWhatsAppFolderUri()?.let { add(it) }
        }
        for (uriStr in folderUris) {
            val scanned = scanWhatsAppTree(Uri.parse(uriStr), onProgress = null)
            collected.addAll(
                scanned.filter { file ->
                    val ext = file.name.substringAfterLast('.', "").lowercase(Locale.ROOT)
                    ext in pageExts || file.mimeType.equals("text/html", true)
                }
            )
        }

        val localDirs = listOf(
            context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) to "Download",
            context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS) to "Documents"
        )
        for ((dir, label) in localDirs) {
            if (dir == null || !dir.exists()) continue
            dir.walkTopDown().filter { it.isFile && !it.name.startsWith(".") }.forEach { file ->
                val ext = file.name.substringAfterLast('.', "").lowercase(Locale.ROOT)
                if (ext in pageExts) {
                    collected.add(
                        ScannedWhatsAppFile(
                            id = "local_page_${file.absolutePath}",
                            uri = Uri.fromFile(file),
                            name = file.name,
                            relativePath = label,
                            mimeType = "text/html",
                            sizeBytes = file.length(),
                            lastModifiedMs = file.lastModified(),
                            category = ToolsFileCategory.DOCUMENTS,
                            isLocalFile = true
                        )
                    )
                }
            }
        }

        val imported = prefs.getStringSet(KEY_IMPORTED_PAGE_URIS, emptySet()).orEmpty()
        for (uriStr in imported) {
            querySingleDocumentUri(Uri.parse(uriStr), isApk = false)?.let { doc ->
                collected.add(doc.copy(mimeType = doc.mimeType.ifBlank { "text/html" }))
            }
        }

        collected.distinctBy { it.uri.toString() }.sortedByDescending { it.lastModifiedMs }
    }

    suspend fun scanAllDeviceOthers(): List<ScannedWhatsAppFile> = withContext(Dispatchers.IO) {
        val knownStandardExts = setOf(
            // Images
            "jpg", "jpeg", "png", "webp", "gif", "heic", "heif", "bmp",
            // Videos
            "mp4", "mkv", "mov", "avi", "webm", "3gp", "m4v", "ts",
            // Audio
            "mp3", "m4a", "wav", "ogg", "flac", "aac", "opus", "amr",
            // Office & PDF
            "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx",
            // APKs & Archives & HTML
            "apk", "apks", "xapk", "aab",
            "zip", "rar", "7z", "tar", "gz", "tgz", "bz2",
            "html", "htm", "mht", "mhtml", "xhtml"
        )
        val collected = mutableListOf<ScannedWhatsAppFile>()

        val folderUris = buildSet {
            addAll(prefs.getStringSet(KEY_MEDIA_FOLDER_URIS, emptySet()).orEmpty())
            getLargeFilesFolderUri()?.let { add(it) }
            getWhatsAppFolderUri()?.let { add(it) }
        }
        for (uriStr in folderUris) {
            val scanned = scanWhatsAppTree(Uri.parse(uriStr), onProgress = null)
            collected.addAll(
                scanned.filter { file ->
                    val ext = file.name.substringAfterLast('.', "").lowercase(Locale.ROOT)
                    ext.isBlank() || ext !in knownStandardExts
                }
            )
        }

        val localDirs = listOf(
            context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) to "Download",
            context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS) to "Documents"
        )
        for ((dir, label) in localDirs) {
            if (dir == null || !dir.exists()) continue
            dir.walkTopDown().filter { it.isFile && !it.name.startsWith(".") }.forEach { file ->
                val ext = file.name.substringAfterLast('.', "").lowercase(Locale.ROOT)
                if (ext.isBlank() || ext !in knownStandardExts) {
                    collected.add(
                        ScannedWhatsAppFile(
                            id = "local_other_${file.absolutePath}",
                            uri = Uri.fromFile(file),
                            name = file.name,
                            relativePath = label,
                            mimeType = guessMimeType(file.name),
                            sizeBytes = file.length(),
                            lastModifiedMs = file.lastModified(),
                            category = ToolsFileCategory.DOCUMENTS,
                            isLocalFile = true
                        )
                    )
                }
            }
        }

        val imported = prefs.getStringSet(KEY_IMPORTED_OTHER_URIS, emptySet()).orEmpty()
        for (uriStr in imported) {
            querySingleDocumentUri(Uri.parse(uriStr), isApk = false)?.let { collected.add(it) }
        }

        collected.distinctBy { it.uri.toString() }.sortedByDescending { it.lastModifiedMs }
    }

    suspend fun scanInstagramMedia(): Pair<List<ScannedWhatsAppFile>, List<ScannedWhatsAppFile>> =
        withContext(Dispatchers.IO) {
            val imageExts = setOf("jpg", "jpeg", "png", "webp", "heic", "heif", "bmp", "gif")
            val videoExts = setOf("mp4", "mkv", "mov", "avi", "webm", "3gp", "m4v")
            val images = mutableListOf<ScannedWhatsAppFile>()
            val videos = mutableListOf<ScannedWhatsAppFile>()

            val folderUris = buildSet {
                addAll(prefs.getStringSet(KEY_MEDIA_FOLDER_URIS, emptySet()).orEmpty())
                getLargeFilesFolderUri()?.let { add(it) }
                getWhatsAppFolderUri()?.let { add(it) }
            }
            for (uriStr in folderUris) {
                val uriLower = uriStr.lowercase(Locale.ROOT)
                val isInstagramTree = uriLower.contains("instagram")
                val scanned = scanWhatsAppTree(Uri.parse(uriStr), onProgress = null)
                for (file in scanned) {
                    val pathLower = file.relativePath.lowercase(Locale.ROOT)
                    val nameLower = file.name.lowercase(Locale.ROOT)
                    val matchesInsta = isInstagramTree ||
                        pathLower.contains("instagram") ||
                        nameLower.contains("instagram") ||
                        nameLower.startsWith("insta")
                    if (!matchesInsta) continue
                    val ext = nameLower.substringAfterLast('.', "")
                    when {
                        file.mimeType.startsWith("video/") || ext in videoExts -> videos.add(file)
                        file.mimeType.startsWith("image/") || ext in imageExts -> images.add(file)
                    }
                }
            }

            // App-owned Instagram / Pictures / Movies directories
            val localRoots = listOfNotNull(
                context.getExternalFilesDir(Environment.DIRECTORY_PICTURES),
                context.getExternalFilesDir(Environment.DIRECTORY_MOVIES),
                context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
            )
            for (root in localRoots) {
                if (!root.exists()) continue
                root.walkTopDown().filter { it.isFile && !it.name.startsWith(".") }.forEach { file ->
                    val pathLower = file.absolutePath.lowercase(Locale.ROOT)
                    val nameLower = file.name.lowercase(Locale.ROOT)
                    if (pathLower.contains("instagram") || nameLower.contains("instagram") || nameLower.startsWith("insta")) {
                        val ext = nameLower.substringAfterLast('.', "")
                        val mime = guessMimeType(file.name)
                        val item = ScannedWhatsAppFile(
                            id = "local_insta_${file.absolutePath}",
                            uri = Uri.fromFile(file),
                            name = file.name,
                            relativePath = "Instagram",
                            mimeType = mime,
                            sizeBytes = file.length(),
                            lastModifiedMs = file.lastModified(),
                            category = if (mime.startsWith("video/") || ext in videoExts) {
                                ToolsFileCategory.VIDEOS
                            } else {
                                ToolsFileCategory.IMAGES
                            },
                            isLocalFile = true
                        )
                        when {
                            mime.startsWith("video/") || ext in videoExts -> videos.add(item)
                            mime.startsWith("image/") || ext in imageExts -> images.add(item)
                        }
                    }
                }
            }

            // Picked Instagram media via zero-permission Photo Picker
            prefs.getStringSet(KEY_IMPORTED_INSTA_IMAGE_URIS, emptySet()).orEmpty().forEach { uriStr ->
                querySingleMediaUri(Uri.parse(uriStr), isVideo = false)?.let {
                    images.add(it.copy(relativePath = "Instagram"))
                }
            }
            prefs.getStringSet(KEY_IMPORTED_INSTA_VIDEO_URIS, emptySet()).orEmpty().forEach { uriStr ->
                querySingleMediaUri(Uri.parse(uriStr), isVideo = true)?.let {
                    videos.add(it.copy(relativePath = "Instagram"))
                }
            }

            Pair(
                images.distinctBy { it.uri.toString() }.sortedByDescending { it.lastModifiedMs },
                videos.distinctBy { it.uri.toString() }.sortedByDescending { it.lastModifiedMs }
            )
        }

    suspend fun readTextPreview(uri: Uri, maxBytes: Int = 64 * 1024): String? = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val buf = ByteArray(maxBytes)
                var total = 0
                while (total < maxBytes) {
                    val read = stream.read(buf, total, maxBytes - total)
                    if (read <= 0) break
                    total += read
                }
                if (total == 0) return@use ""
                // Detect binary content (NUL bytes)
                val binaryCount = (0 until minOf(total, 512)).count { buf[it] == 0.toByte() }
                if (binaryCount > 2) return@use null
                String(buf, 0, total, Charsets.UTF_8)
            }
        }.getOrNull()
    }

    suspend fun loadStorageVolumes(): List<StorageVolumeInfo> = withContext(Dispatchers.IO) {
        val volumes = mutableListOf<StorageVolumeInfo>()

        // 1. Real Internal Storage stats via StatFs
        val internalStat = runCatching { StatFs(Environment.getDataDirectory().path) }.getOrNull()
        val internalAvail = internalStat?.availableBytes ?: 0L
        val internalTotal = internalStat?.totalBytes ?: 0L
        val primaryLocalRoot = context.getExternalFilesDir(null)?.absolutePath
            ?: context.filesDir.absolutePath

        volumes.add(
            StorageVolumeInfo(
                id = "internal_primary",
                label = "Internal storage",
                isPrimary = true,
                availableBytes = internalAvail,
                totalBytes = internalTotal,
                rootDirectoryPath = primaryLocalRoot
            )
        )

        // 2. Detect real mounted removable SD cards / external volumes via StorageManager & getExternalFilesDirs
        val extDirs = context.getExternalFilesDirs(null).orEmpty().filterNotNull()
        val seenPaths = mutableSetOf<String>()
        if (extDirs.isNotEmpty()) {
            seenPaths.add(extDirs.first().absolutePath)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            val sm = context.getSystemService(StorageManager::class.java)
            sm?.storageVolumes?.forEachIndexed { idx, vol ->
                if (!vol.isPrimary && vol.state == Environment.MEDIA_MOUNTED) {
                    val dirPath = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        vol.directory?.absolutePath
                    } else {
                        extDirs.getOrNull(idx)?.absolutePath
                    }
                    val statTarget = dirPath ?: extDirs.drop(1).firstOrNull()?.absolutePath
                    val stat = statTarget?.let { runCatching { StatFs(it) }.getOrNull() }
                    val label = runCatching { vol.getDescription(context) }.getOrNull()
                        ?.takeIf { it.isNotBlank() } ?: "SD card"
                    val browsePath = extDirs.drop(1).firstOrNull()?.absolutePath ?: dirPath
                    if (browsePath != null) seenPaths.add(browsePath)
                    volumes.add(
                        StorageVolumeInfo(
                            id = "removable_${vol.uuid ?: idx}",
                            label = label,
                            isPrimary = false,
                            availableBytes = stat?.availableBytes ?: 0L,
                            totalBytes = stat?.totalBytes ?: 0L,
                            rootDirectoryPath = browsePath
                        )
                    )
                }
            }
        }

        // Fallback check for secondary external files directories (e.g., emulated/physical SD cards)
        extDirs.drop(1).forEachIndexed { idx, dir ->
            if (dir.exists() && dir.absolutePath !in seenPaths) {
                val stat = runCatching { StatFs(dir.absolutePath) }.getOrNull()
                volumes.add(
                    StorageVolumeInfo(
                        id = "sd_fallback_$idx",
                        label = "SD card",
                        isPrimary = false,
                        availableBytes = stat?.availableBytes ?: 0L,
                        totalBytes = stat?.totalBytes ?: 0L,
                        rootDirectoryPath = dir.absolutePath
                    )
                )
            }
        }

        // 3. Also surface any user-connected SAF root folders so they can browse full device directories
        val connectedTrees = buildSet {
            addAll(prefs.getStringSet(KEY_MEDIA_FOLDER_URIS, emptySet()).orEmpty())
            getLargeFilesFolderUri()?.let { add(it) }
            getWhatsAppFolderUri()?.let { add(it) }
        }
        connectedTrees.forEachIndexed { idx, uriStr ->
            val treeUri = Uri.parse(uriStr)
            val label = runCatching {
                val docId = DocumentsContract.getTreeDocumentId(treeUri)
                docId.substringAfter(':').substringAfterLast('/').ifBlank { "Connected folder" }
            }.getOrDefault("Connected folder")
            volumes.add(
                StorageVolumeInfo(
                    id = "saf_root_$idx",
                    label = label,
                    isPrimary = false,
                    availableBytes = 0L,
                    totalBytes = 0L,
                    rootDirectoryPath = null,
                    connectedTreeUri = treeUri
                )
            )
        }

        volumes
    }

    suspend fun listLocalDirectory(dirPath: String): List<StorageBrowseEntry> = withContext(Dispatchers.IO) {
        val dir = File(dirPath)
        if (!dir.exists() || !dir.isDirectory) return@withContext emptyList()
        val children = dir.listFiles().orEmpty()
        children
            .filter { !it.name.startsWith(".") }
            .map { child ->
                val isDir = child.isDirectory
                StorageBrowseEntry(
                    id = "local_${child.absolutePath}",
                    name = child.name,
                    isDirectory = isDir,
                    sizeBytes = if (isDir) 0L else child.length(),
                    lastModifiedMs = child.lastModified(),
                    mimeType = if (isDir) DocumentsContract.Document.MIME_TYPE_DIR else guessMimeType(child.name),
                    uri = Uri.fromFile(child),
                    isLocalFile = true,
                    localPath = child.absolutePath,
                    childCount = if (isDir) child.listFiles()?.count { !it.name.startsWith(".") } ?: 0 else null
                )
            }
            .sortedWith(compareByDescending<StorageBrowseEntry> { it.isDirectory }.thenBy { it.name.lowercase(Locale.ROOT) })
    }

    suspend fun listSafDirectory(
        treeUri: Uri,
        parentDocumentId: String?
    ): List<StorageBrowseEntry> = withContext(Dispatchers.IO) {
        val results = mutableListOf<StorageBrowseEntry>()
        runCatching {
            val docId = parentDocumentId ?: DocumentsContract.getTreeDocumentId(treeUri)
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, docId)
            val projection = arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE,
                DocumentsContract.Document.COLUMN_SIZE,
                DocumentsContract.Document.COLUMN_LAST_MODIFIED
            )
            context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                val sizeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
                val modIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)

                while (cursor.moveToNext()) {
                    val childId = if (idIdx >= 0) cursor.getString(idIdx) else continue
                    val name = (if (nameIdx >= 0) cursor.getString(nameIdx) else null) ?: continue
                    if (name.startsWith(".")) continue
                    val mime = (if (mimeIdx >= 0) cursor.getString(mimeIdx) else null) ?: "application/octet-stream"
                    val isDir = mime == DocumentsContract.Document.MIME_TYPE_DIR
                    val size = if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) cursor.getLong(sizeIdx) else 0L
                    val modified = if (modIdx >= 0 && !cursor.isNull(modIdx)) cursor.getLong(modIdx) else 0L
                    val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, childId)
                    results.add(
                        StorageBrowseEntry(
                            id = "saf_${treeUri}_$childId",
                            name = name,
                            isDirectory = isDir,
                            sizeBytes = size,
                            lastModifiedMs = modified,
                            mimeType = mime,
                            uri = docUri,
                            isLocalFile = false,
                            treeUri = treeUri,
                            documentId = childId
                        )
                    )
                }
            }
        }
        results.sortedWith(compareByDescending<StorageBrowseEntry> { it.isDirectory }.thenBy { it.name.lowercase(Locale.ROOT) })
    }

    fun persistTreePermission(uri: Uri, isStatusFolder: Boolean) {
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        runCatching {
            context.contentResolver.takePersistableUriPermission(uri, flags)
        }.onFailure {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
        }
        prefs.edit()
            .putString(if (isStatusFolder) KEY_STATUS_FOLDER_URI else KEY_WHATSAPP_FOLDER_URI, uri.toString())
            .apply()
    }

    suspend fun loadSnapshot(): ToolsStorageSnapshot = withContext(Dispatchers.IO) {
        val savedItems = loadSavedStatuses()
        val savedNames = savedItems.map { it.name.lowercase(Locale.ROOT) }.toSet()

        val statusUriStr = getStatusFolderUri()
        val recentItems = if (!statusUriStr.isNullOrBlank()) {
            scanStatusTree(Uri.parse(statusUriStr), savedNames)
        } else {
            emptyList()
        }

        val waUriStr = getWhatsAppFolderUri()
        val waFiles = if (!waUriStr.isNullOrBlank()) {
            scanWhatsAppTree(Uri.parse(waUriStr), onProgress = null)
        } else {
            emptyList()
        }

        val junkBytes = directorySize(context.cacheDir) +
            (context.externalCacheDir?.let { directorySize(it) } ?: 0L)
        val webCacheBytes = computeWebViewCacheBytes()

        val downloadsDir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
        val downloadsCount = downloadsDir?.walkTopDown()?.count { it.isFile } ?: 0

        val allVideos = scanAllDeviceVideos()
        val allImages = scanAllDeviceImages()
        val allApks = scanAllDeviceApks()
        val allZips = scanAllDeviceZips()
        val allPages = scanAllDevicePages()
        val (instaImgs, instaVids) = scanInstagramMedia()
        val allOthers = scanAllDeviceOthers()
        val storageVolumes = loadStorageVolumes()

        val musicFiles = waFiles.filter {
            it.category == ToolsFileCategory.AUDIO || it.category == ToolsFileCategory.VOICE_NOTES
        }
        val docFiles = waFiles.filter { it.category == ToolsFileCategory.DOCUMENTS }
        val largeFolderUriStr = getLargeFilesFolderUri()
        val extraLargeScanFiles = if (!largeFolderUriStr.isNullOrBlank()) {
            scanWhatsAppTree(Uri.parse(largeFolderUriStr), onProgress = null)
        } else {
            emptyList()
        }
        val combinedLargeCandidates = (waFiles + extraLargeScanFiles + allVideos).distinctBy { it.uri.toString() }
        val largeFilesBytes = combinedLargeCandidates.asSequence()
            .filter { it.sizeBytes >= LARGE_FILE_THRESHOLD_BYTES }
            .sumOf { it.sizeBytes }
        val videosBytes = allVideos.sumOf { it.sizeBytes }

        ToolsStorageSnapshot(
            statusFolderUri = statusUriStr,
            whatsAppFolderUri = waUriStr,
            recentStatuses = recentItems,
            savedStatuses = savedItems,
            whatsAppFiles = waFiles,
            downloadsCount = downloadsCount,
            musicCount = musicFiles.size,
            videosCount = allVideos.size,
            documentsCount = docFiles.size,
            imagesCount = allImages.size,
            appsCount = allApks.size,
            zipsCount = allZips.size,
            pagesCount = allPages.size,
            instagramCount = instaImgs.size + instaVids.size,
            othersCount = allOthers.size,
            storageCount = storageVolumes.size,
            largeFilesBytes = largeFilesBytes,
            videosBytes = videosBytes,
            junkBytes = junkBytes,
            webCacheBytes = webCacheBytes,
            latestAudio = musicFiles.maxByOrNull { it.lastModifiedMs }
        )
    }

    suspend fun runWhatsAppScan(
        onProgress: (Int) -> Unit
    ): List<ScannedWhatsAppFile> = withContext(Dispatchers.IO) {
        val mainHandler = android.os.Handler(android.os.Looper.getMainLooper())
        val waUriStr = getWhatsAppFolderUri()
        val collected = if (!waUriStr.isNullOrBlank()) {
            scanWhatsAppTree(Uri.parse(waUriStr)) { pct ->
                val clamped = pct.coerceIn(5, 99)
                mainHandler.post { onProgress(clamped) }
            }
        } else {
            // Even when no SAF folder is connected yet, scan app-owned dirs realistically.
            scanLocalAppFiles()
        }
        mainHandler.post { onProgress(100) }
        collected
    }

    private fun loadSavedStatuses(): List<StatusMediaItem> {
        val files = savedStatusDir.listFiles()?.filter { it.isFile } ?: emptyList()
        return files.sortedByDescending { it.lastModified() }.map { file ->
            val mime = guessMimeType(file.name)
            StatusMediaItem(
                id = "saved_${file.name}",
                uri = Uri.fromFile(file),
                name = file.name,
                mimeType = mime,
                sizeBytes = file.length(),
                lastModifiedMs = file.lastModified(),
                mediaType = classifyStatusMediaType(file.name, mime),
                isSaved = true
            )
        }
    }

    suspend fun saveStatus(item: StatusMediaItem): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val safeName = item.name.replace(Regex("[^a-zA-Z0-9._-]"), "_")
                .ifBlank { "status_${System.currentTimeMillis()}" }
            val dest = File(savedStatusDir, safeName)
            context.contentResolver.openInputStream(item.uri)?.use { input ->
                dest.outputStream().use { output -> input.copyTo(output) }
            } ?: return@withContext false

            // Also save to public Pictures/Movies "QuickBrowse" on API 29+ (zero permissions needed).
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                copyToMediaStore(dest, safeName, item.mimeType, item.mediaType)
            }
            true
        }.getOrDefault(false)
    }

    suspend fun saveAllStatuses(items: List<StatusMediaItem>): Int = withContext(Dispatchers.IO) {
        var saved = 0
        for (item in items) {
            if (!item.isSaved && saveStatus(item)) {
                saved++
            }
        }
        saved
    }

    suspend fun deleteSavedStatus(item: StatusMediaItem): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val file = File(savedStatusDir, item.name)
            if (file.exists()) file.delete() else false
        }.getOrDefault(false)
    }

    suspend fun deleteWhatsAppFiles(files: List<ScannedWhatsAppFile>): Int = withContext(Dispatchers.IO) {
        var deleted = 0
        for (file in files) {
            val ok = runCatching {
                if (file.isLocalFile) {
                    val path = file.uri.path
                    if (path != null) File(path).delete() else false
                } else {
                    DocumentsContract.deleteDocument(context.contentResolver, file.uri)
                }
            }.getOrDefault(false)
            if (ok) deleted++
        }
        deleted
    }

    suspend fun moveFileToAppFolder(
        file: ScannedWhatsAppFile,
        folderName: String
    ): ScannedWhatsAppFile? = withContext(Dispatchers.IO) {
        try {
            val targetDir = when (folderName.lowercase(Locale.ROOT)) {
                "downloads" -> context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
                "documents" -> context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS)
                "music" -> context.getExternalFilesDir(Environment.DIRECTORY_MUSIC)
                "saved" -> savedStatusDir
                else -> context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
            } ?: return@withContext null
            if (!targetDir.exists()) targetDir.mkdirs()

            val destFile = File(targetDir, file.name)
            if (file.isLocalFile && file.uri.path == destFile.absolutePath) {
                return@withContext file
            }

            val copied = context.contentResolver.openInputStream(file.uri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output, bufferSize = 16 * 1024)
                    output.flush()
                    true
                }
            } ?: false

            if (!copied || !destFile.exists()) return@withContext null

            if (file.isLocalFile) {
                file.uri.path?.let { runCatching { File(it).delete() } }
            } else {
                runCatching { DocumentsContract.deleteDocument(context.contentResolver, file.uri) }
            }
            removeImportedDocumentUri(file.uri)

            file.copy(
                id = "local_${destFile.absolutePath}",
                uri = Uri.fromFile(destFile),
                relativePath = folderName,
                sizeBytes = destFile.length(),
                lastModifiedMs = destFile.lastModified(),
                isLocalFile = true
            )
        } catch (_: Throwable) {
            null
        }
    }

    suspend fun loadLocalRecentFiles(): List<ScannedWhatsAppFile> = withContext(Dispatchers.IO) {
        val out = mutableListOf<ScannedWhatsAppFile>()
        val dirs = listOf(
            context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) to "Downloads",
            context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS) to "Documents",
            context.getExternalFilesDir(Environment.DIRECTORY_MUSIC) to "Music",
            context.getExternalFilesDir(Environment.DIRECTORY_MOVIES) to "Movies",
            context.getExternalFilesDir(Environment.DIRECTORY_PICTURES) to "Pictures",
            savedStatusDir to "Saved statuses"
        )
        for ((dir, label) in dirs) {
            if (dir == null || !dir.exists()) continue
            dir.walkTopDown().filter { it.isFile && !it.name.startsWith(".") }.forEach { file ->
                val mime = guessMimeType(file.name)
                out.add(
                    ScannedWhatsAppFile(
                        id = "local_${file.absolutePath}",
                        uri = Uri.fromFile(file),
                        name = file.name,
                        relativePath = label,
                        mimeType = mime,
                        sizeBytes = file.length(),
                        lastModifiedMs = file.lastModified(),
                        category = classifyWhatsAppCategory(file.name, label, mime),
                        isLocalFile = true
                    )
                )
            }
        }

        // Include connected SAF folders and imported files
        val folderUris = buildSet {
            addAll(prefs.getStringSet(KEY_MEDIA_FOLDER_URIS, emptySet()).orEmpty())
            getLargeFilesFolderUri()?.let { add(it) }
        }
        for (uriStr in folderUris) {
            out.addAll(scanWhatsAppTree(Uri.parse(uriStr), onProgress = null))
        }

        listOf(
            KEY_IMPORTED_APK_URIS to true,
            KEY_IMPORTED_ZIP_URIS to false,
            KEY_IMPORTED_PAGE_URIS to false,
            KEY_IMPORTED_OTHER_URIS to false
        ).forEach { (key, isApk) ->
            prefs.getStringSet(key, emptySet()).orEmpty().forEach { uriStr ->
                querySingleDocumentUri(Uri.parse(uriStr), isApk = isApk)?.let { out.add(it) }
            }
        }

        out.distinctBy { it.uri.toString() }.sortedByDescending { it.lastModifiedMs }
    }

    suspend fun scanLargeFiles(): LargeFilesScanResult = withContext(Dispatchers.IO) {
        val collected = mutableListOf<ScannedWhatsAppFile>()
        val largeFolderUri = getLargeFilesFolderUri()
        val waFolderUri = getWhatsAppFolderUri()

        if (!largeFolderUri.isNullOrBlank()) {
            collected.addAll(scanWhatsAppTree(Uri.parse(largeFolderUri), onProgress = null))
        }
        if (!waFolderUri.isNullOrBlank() && waFolderUri != largeFolderUri) {
            collected.addAll(scanWhatsAppTree(Uri.parse(waFolderUri), onProgress = null))
        }
        collected.addAll(loadLocalRecentFiles())

        val deduped = collected
            .distinctBy { it.uri.toString() }
            .filter { it.sizeBytes > 0L }
            .sortedByDescending { it.sizeBytes }

        val overThreshold = deduped.filter { it.sizeBytes >= LARGE_FILE_THRESHOLD_BYTES }
        val effectiveLarge = if (overThreshold.isNotEmpty()) overThreshold else deduped

        val largeMedia = effectiveLarge.filter { file ->
            file.category == ToolsFileCategory.IMAGES ||
                file.category == ToolsFileCategory.VIDEOS ||
                file.mimeType.startsWith("image/") ||
                file.mimeType.startsWith("video/")
        }

        LargeFilesScanResult(
            allLargeFiles = effectiveLarge,
            largeMediaFiles = largeMedia,
            hasConnectedStorageFolder = !largeFolderUri.isNullOrBlank() || !waFolderUri.isNullOrBlank()
        )
    }

    suspend fun scanVideosByCategory(): VideoCleanScanResult = withContext(Dispatchers.IO) {
        val collected = mutableListOf<ScannedWhatsAppFile>()
        val largeFolderUri = getLargeFilesFolderUri()
        val waFolderUri = getWhatsAppFolderUri()

        if (!largeFolderUri.isNullOrBlank()) {
            collected.addAll(scanWhatsAppTree(Uri.parse(largeFolderUri), onProgress = null))
        }
        if (!waFolderUri.isNullOrBlank() && waFolderUri != largeFolderUri) {
            collected.addAll(scanWhatsAppTree(Uri.parse(waFolderUri), onProgress = null))
        }
        collected.addAll(loadLocalRecentFiles())

        val videoExts = setOf("mp4", "mkv", "3gp", "mov", "webm", "avi", "m4v")
        val allVideos = collected
            .distinctBy { it.uri.toString() }
            .filter { file ->
                val ext = file.name.substringAfterLast('.', "").lowercase(Locale.ROOT)
                file.category == ToolsFileCategory.VIDEOS ||
                    file.mimeType.startsWith("video/") ||
                    ext in videoExts
            }
            .sortedByDescending { it.lastModifiedMs }

        val grouped = VideoCleanBucket.entries.associateWith { mutableListOf<ScannedWhatsAppFile>() }
        for (video in allVideos) {
            val bucket = classifyVideoCleanBucket(video)
            grouped[bucket]?.add(video)
        }

        VideoCleanScanResult(
            videosByBucket = grouped.mapValues { it.value.toList() },
            hasConnectedFolder = !largeFolderUri.isNullOrBlank() || !waFolderUri.isNullOrBlank()
        )
    }

    private fun classifyVideoCleanBucket(file: ScannedWhatsAppFile): VideoCleanBucket {
        val pathLower = file.relativePath.lowercase(Locale.ROOT)
        val nameLower = file.name.lowercase(Locale.ROOT)
        return when {
            pathLower.contains("whatsapp") || nameLower.contains("-wa") || pathLower.contains("saved statuses") ->
                VideoCleanBucket.WHATSAPP
            pathLower.contains("instagram") || nameLower.contains("instagram") || nameLower.startsWith("insta_") ->
                VideoCleanBucket.INSTAGRAM
            pathLower.contains("screen") || pathLower.contains("record") ||
                nameLower.startsWith("record_") || nameLower.contains("screenrecord") ||
                nameLower.contains("screen_recording") ->
                VideoCleanBucket.SCREEN_RECORDINGS
            pathLower.contains("camera") || pathLower.contains("dcim") || pathLower.contains("cuecam") ||
                nameLower.startsWith("vid_") || nameLower.startsWith("pxl_") ->
                VideoCleanBucket.CAMERA
            file.isLocalFile || pathLower.contains("gravity") || pathLower.contains("downloads") ->
                VideoCleanBucket.GRAVITY
            else -> VideoCleanBucket.OTHER
        }
    }

    suspend fun renameFile(uri: Uri, isLocalFile: Boolean, newName: String): Uri? = withContext(Dispatchers.IO) {
        runCatching {
            if (isLocalFile) {
                val path = uri.path ?: return@withContext null
                val src = File(path)
                if (!src.exists()) return@withContext null
                val dst = File(src.parentFile, newName)
                if (src.renameTo(dst)) Uri.fromFile(dst) else null
            } else {
                DocumentsContract.renameDocument(context.contentResolver, uri, newName)
            }
        }.getOrNull()
    }

    suspend fun cleanAppJunk(): Long = withContext(Dispatchers.IO) {
        val before = directorySize(context.cacheDir) +
            (context.externalCacheDir?.let { directorySize(it) } ?: 0L)
        deleteChildren(context.cacheDir)
        context.externalCacheDir?.let { deleteChildren(it) }
        val after = directorySize(context.cacheDir) +
            (context.externalCacheDir?.let { directorySize(it) } ?: 0L)
        (before - after).coerceAtLeast(0L)
    }

    suspend fun cleanWebCache(webView: WebView?): Long = withContext(Dispatchers.IO) {
        val before = computeWebViewCacheBytes()
        withContext(Dispatchers.Main) {
            runCatching { webView?.clearCache(true) }
        }
        val webViewCacheDir = File(context.cacheDir, "WebView")
        if (webViewCacheDir.exists()) deleteChildren(webViewCacheDir)
        val appWebViewDir = File(context.dataDir, "cache/WebView")
        if (appWebViewDir.exists()) deleteChildren(appWebViewDir)
        val after = computeWebViewCacheBytes()
        (before - after).coerceAtLeast(0L)
    }

    suspend fun scanWebCacheBreakdown(): WebCacheBreakdown = withContext(Dispatchers.IO) {
        val webViewDefaultDir = File(context.dataDir, "app_webview/Default")
        val mediaCacheDirs = listOf(
            File(webViewDefaultDir, "Media Cache"),
            File(context.cacheDir, "WebView/Default/Media Cache")
        )
        val imageCacheDirs = listOf(
            File(context.cacheDir, "image_cache"),
            File(context.cacheDir, "WebView/Default/HTTP Cache"),
            File(context.cacheDir, "http_cache"),
            File(webViewDefaultDir, "Cache"),
            File(webViewDefaultDir, "Code Cache")
        )
        val siteDataDirs = listOf(
            File(webViewDefaultDir, "Local Storage"),
            File(webViewDefaultDir, "IndexedDB"),
            File(webViewDefaultDir, "Service Worker"),
            File(webViewDefaultDir, "Session Storage"),
            File(webViewDefaultDir, "Databases"),
            File(webViewDefaultDir, "Cache Storage"),
            File(webViewDefaultDir, "GPUCache"),
            File(webViewDefaultDir, "Shared Dictionary"),
            File(webViewDefaultDir, "WebStorage")
        )

        val videoExts = setOf("mp4", "webm", "m4s", "ts", "mkv", "mov")
        var cachedVideosBytes = mediaCacheDirs.sumOf { directorySize(it) }
        var cachedImagesBytes = imageCacheDirs.sumOf { directorySize(it) }

        // Also scan remaining cacheDir files outside explicit subfolders
        val knownCacheSubdirs = setOf("image_cache", "http_cache", "WebView")
        var systemDataBytes = directorySize(context.codeCacheDir) +
            (context.externalCacheDir?.let { directorySize(it) } ?: 0L)
        context.cacheDir.listFiles()?.forEach { child ->
            if (child.name in knownCacheSubdirs) return@forEach
            if (child.isFile) {
                val ext = child.name.substringAfterLast('.', "").lowercase(Locale.ROOT)
                when {
                    ext in videoExts -> cachedVideosBytes += child.length()
                    ext in setOf("jpg", "jpeg", "png", "webp", "gif") -> cachedImagesBytes += child.length()
                    else -> systemDataBytes += child.length()
                }
            } else {
                systemDataBytes += directorySize(child)
            }
        }

        // Remaining WebView cache files directly inside cacheDir/WebView (not HTTP/Media)
        val webViewRootCache = File(context.cacheDir, "WebView")
        if (webViewRootCache.exists()) {
            val totalWvCache = directorySize(webViewRootCache)
            val alreadyCounted = directorySize(File(webViewRootCache, "Default/HTTP Cache")) +
                directorySize(File(webViewRootCache, "Default/Media Cache"))
            cachedImagesBytes += (totalWvCache - alreadyCounted).coerceAtLeast(0L)
        }

        val siteDataBytes = siteDataDirs.sumOf { directorySize(it) } +
            listOf("Cookies", "Cookies-journal", "QuotaManager", "QuotaManager-journal", "Web Data", "Web Data-journal")
                .map { File(webViewDefaultDir, it) }
                .filter { it.exists() && it.isFile }
                .sumOf { it.length() }

        WebCacheBreakdown(
            cachedVideosBytes = cachedVideosBytes,
            cachedImagesBytes = cachedImagesBytes,
            systemDataBytes = systemDataBytes,
            siteDataBytes = siteDataBytes
        )
    }

    suspend fun cleanWebCacheSelective(
        webView: WebView?,
        cleanVideos: Boolean,
        cleanImages: Boolean,
        cleanSystemData: Boolean,
        cleanSiteData: Boolean,
        cleanInputRecord: Boolean,
        cleanCookies: Boolean,
        cleanSavedPasswords: Boolean
    ): WebCacheBreakdown = withContext(Dispatchers.IO) {
        val webViewDefaultDir = File(context.dataDir, "app_webview/Default")

        if (cleanVideos) {
            deleteChildren(File(webViewDefaultDir, "Media Cache"))
            deleteChildren(File(context.cacheDir, "WebView/Default/Media Cache"))
        }

        if (cleanImages) {
            withContext(Dispatchers.Main) {
                runCatching { webView?.clearCache(true) }
            }
            deleteChildren(File(context.cacheDir, "image_cache"))
            deleteChildren(File(context.cacheDir, "http_cache"))
            deleteChildren(File(context.cacheDir, "WebView"))
            deleteChildren(File(webViewDefaultDir, "Cache"))
            deleteChildren(File(webViewDefaultDir, "Code Cache"))
        }

        if (cleanSystemData) {
            val knownCacheSubdirs = setOf("image_cache", "http_cache", "WebView")
            context.cacheDir.listFiles()?.forEach { child ->
                if (child.name !in knownCacheSubdirs) {
                    runCatching { child.deleteRecursively() }
                }
            }
            deleteChildren(context.externalCacheDir)
            deleteChildren(context.codeCacheDir)
        }

        if (cleanSiteData) {
            withContext(Dispatchers.Main) {
                runCatching { WebStorage.getInstance().deleteAllData() }
            }
            listOf(
                "Local Storage",
                "IndexedDB",
                "Service Worker",
                "Session Storage",
                "Databases",
                "Cache Storage",
                "GPUCache",
                "Shared Dictionary",
                "WebStorage"
            ).forEach { dirName ->
                deleteChildren(File(webViewDefaultDir, dirName))
            }
        }

        if (cleanInputRecord) {
            withContext(Dispatchers.Main) {
                runCatching { webView?.clearFormData() }
                @Suppress("DEPRECATION")
                runCatching { WebViewDatabase.getInstance(context).clearFormData() }
            }
        }

        if (cleanCookies) {
            withContext(Dispatchers.Main) {
                runCatching {
                    CookieManager.getInstance().removeAllCookies(null)
                    CookieManager.getInstance().flush()
                }
            }
        }

        if (cleanSavedPasswords) {
            withContext(Dispatchers.Main) {
                @Suppress("DEPRECATION")
                runCatching { WebViewDatabase.getInstance(context).clearUsernamePassword() }
                runCatching { WebViewDatabase.getInstance(context).clearHttpAuthUsernamePassword() }
            }
        }

        scanWebCacheBreakdown()
    }

    fun toggleAudioPlayback(
        uri: Uri,
        onStateChanged: (isPlaying: Boolean, activeUri: String?) -> Unit,
        onError: (String) -> Unit
    ) {
        val uriKey = uri.toString()
        if (currentPlayingUri == uriKey && mediaPlayer?.isPlaying == true) {
            stopAudio()
            onStateChanged(false, null)
            return
        }
        stopAudio()
        runCatching {
            val player = MediaPlayer().apply {
                setDataSource(context, uri)
                setOnPreparedListener {
                    it.start()
                    currentPlayingUri = uriKey
                    onStateChanged(true, uriKey)
                }
                setOnCompletionListener {
                    stopAudio()
                    onStateChanged(false, null)
                }
                setOnErrorListener { _, _, _ ->
                    stopAudio()
                    onStateChanged(false, null)
                    onError("Could not play this audio file")
                    true
                }
                prepareAsync()
            }
            mediaPlayer = player
        }.onFailure {
            stopAudio()
            onStateChanged(false, null)
            onError("Could not open audio file")
        }
    }

    fun stopAudio() {
        runCatching { mediaPlayer?.stop() }
        runCatching { mediaPlayer?.release() }
        mediaPlayer = null
        currentPlayingUri = null
    }

    private fun scanStatusTree(
        treeUri: Uri,
        savedNames: Set<String>
    ): List<StatusMediaItem> {
        val out = mutableListOf<StatusMediaItem>()
        val rootDocId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull()
            ?: return out
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, rootDocId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_SIZE,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED
        )
        runCatching {
            context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                val sizeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
                val modIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)

                while (cursor.moveToNext()) {
                    val docId = if (idIdx >= 0) cursor.getString(idIdx) else continue
                    val name = (if (nameIdx >= 0) cursor.getString(nameIdx) else null) ?: continue
                    if (name.equals(".nomedia", ignoreCase = true) || name.startsWith(".")) continue
                    val mime = (if (mimeIdx >= 0) cursor.getString(mimeIdx) else null)
                        ?: guessMimeType(name)
                    if (mime == DocumentsContract.Document.MIME_TYPE_DIR) continue
                    val size = if (sizeIdx >= 0) cursor.getLong(sizeIdx) else 0L
                    val modified = if (modIdx >= 0) cursor.getLong(modIdx) else 0L
                    val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                    out.add(
                        StatusMediaItem(
                            id = docId,
                            uri = docUri,
                            name = name,
                            mimeType = mime,
                            sizeBytes = size,
                            lastModifiedMs = modified,
                            mediaType = classifyStatusMediaType(name, mime),
                            isSaved = savedNames.contains(name.lowercase(Locale.ROOT))
                        )
                    )
                }
            }
        }
        return out.sortedByDescending { it.lastModifiedMs }
    }

    private fun scanWhatsAppTree(
        treeUri: Uri,
        onProgress: ((Int) -> Unit)?
    ): List<ScannedWhatsAppFile> {
        val out = mutableListOf<ScannedWhatsAppFile>()
        val rootDocId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull()
            ?: return out
        val queue = ArrayDeque<Pair<String, String>>()
        queue.add(rootDocId to "")

        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_SIZE,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED
        )

        var visitedDirs = 0
        val maxDirs = 180
        val maxFiles = 4000
        val skipDirs = setOf(".statuses", ".shared", ".links", ".trash", ".thumbs")

        while (queue.isNotEmpty() && visitedDirs < maxDirs && out.size < maxFiles) {
            val (dirId, relPath) = queue.removeFirst()
            visitedDirs++
            onProgress?.invoke(((visitedDirs.toFloat() / (visitedDirs + queue.size).coerceAtLeast(1)) * 96f).toInt())

            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, dirId)
            runCatching {
                context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                    val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                    val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                    val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                    val sizeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
                    val modIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)

                    while (cursor.moveToNext() && out.size < maxFiles) {
                        val docId = if (idIdx >= 0) cursor.getString(idIdx) else continue
                        val name = (if (nameIdx >= 0) cursor.getString(nameIdx) else null) ?: continue
                        val mime = (if (mimeIdx >= 0) cursor.getString(mimeIdx) else null) ?: ""
                        if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                            val dirLower = name.lowercase(Locale.ROOT)
                            if (dirLower !in skipDirs && !dirLower.startsWith(".")) {
                                queue.add(docId to if (relPath.isEmpty()) name else "$relPath/$name")
                            }
                            continue
                        }
                        if (name.equals(".nomedia", ignoreCase = true) || name.startsWith(".")) continue
                        val resolvedMime = mime.ifBlank { guessMimeType(name) }
                        val size = if (sizeIdx >= 0) cursor.getLong(sizeIdx) else 0L
                        val modified = if (modIdx >= 0) cursor.getLong(modIdx) else 0L
                        val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                        out.add(
                            ScannedWhatsAppFile(
                                id = docId,
                                uri = docUri,
                                name = name,
                                relativePath = relPath,
                                mimeType = resolvedMime,
                                sizeBytes = size,
                                lastModifiedMs = modified,
                                category = classifyWhatsAppCategory(name, relPath, resolvedMime),
                                isLocalFile = false
                            )
                        )
                    }
                }
            }
        }
        return out
    }

    private fun scanLocalAppFiles(): List<ScannedWhatsAppFile> {
        val out = mutableListOf<ScannedWhatsAppFile>()
        savedStatusDir.listFiles()?.filter { it.isFile }?.forEach { file ->
            val mime = guessMimeType(file.name)
            out.add(
                ScannedWhatsAppFile(
                    id = "local_${file.name}",
                    uri = Uri.fromFile(file),
                    name = file.name,
                    relativePath = "Saved statuses",
                    mimeType = mime,
                    sizeBytes = file.length(),
                    lastModifiedMs = file.lastModified(),
                    category = classifyWhatsAppCategory(file.name, "saved", mime),
                    isLocalFile = true
                )
            )
        }
        return out
    }

    private fun copyToMediaStore(
        source: File,
        displayName: String,
        mimeType: String,
        mediaType: StatusMediaType
    ) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
        val (collection, relDir) = when (mediaType) {
            StatusMediaType.IMAGE -> MediaStore.Images.Media.EXTERNAL_CONTENT_URI to "${Environment.DIRECTORY_PICTURES}/QuickBrowse"
            StatusMediaType.VIDEO -> MediaStore.Video.Media.EXTERNAL_CONTENT_URI to "${Environment.DIRECTORY_MOVIES}/QuickBrowse"
            StatusMediaType.AUDIO -> MediaStore.Audio.Media.EXTERNAL_CONTENT_URI to "${Environment.DIRECTORY_MUSIC}/QuickBrowse"
        }
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
            put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
            put(MediaStore.MediaColumns.RELATIVE_PATH, relDir)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        runCatching {
            val inserted = context.contentResolver.insert(collection, values) ?: return
            context.contentResolver.openOutputStream(inserted)?.use { out ->
                source.inputStream().use { input -> input.copyTo(out) }
            }
            values.clear()
            values.put(MediaStore.MediaColumns.IS_PENDING, 0)
            context.contentResolver.update(inserted, values, null, null)
        }
    }

    private fun computeWebViewCacheBytes(): Long {
        val candidates = listOf(
            File(context.cacheDir, "WebView"),
            File(context.cacheDir, "http_cache"),
            File(context.dataDir, "cache/WebView"),
            File(context.dataDir, "app_webview/Default/Cache")
        )
        return candidates.filter { it.exists() }.sumOf { directorySize(it) }
    }

    private fun directorySize(dir: File?): Long {
        if (dir == null || !dir.exists()) return 0L
        return runCatching {
            dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        }.getOrDefault(0L)
    }

    private fun deleteChildren(dir: File?) {
        if (dir == null || !dir.exists()) return
        dir.listFiles()?.forEach { child ->
            runCatching { child.deleteRecursively() }
        }
    }

    private fun guessMimeType(fileName: String): String {
        val ext = fileName.substringAfterLast('.', "").lowercase(Locale.ROOT)
        if (ext.isBlank()) return "application/octet-stream"
        return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: when (ext) {
            "opus" -> "audio/ogg"
            "webp" -> "image/webp"
            "crypt14", "crypt15", "db" -> "application/octet-stream"
            else -> "application/octet-stream"
        }
    }

    private fun classifyStatusMediaType(name: String, mime: String): StatusMediaType {
        val lower = name.lowercase(Locale.ROOT)
        return when {
            mime.startsWith("video/") || lower.endsWith(".mp4") || lower.endsWith(".3gp") || lower.endsWith(".mkv") -> StatusMediaType.VIDEO
            mime.startsWith("audio/") || lower.endsWith(".mp3") || lower.endsWith(".opus") || lower.endsWith(".m4a") || lower.endsWith(".aac") -> StatusMediaType.AUDIO
            else -> StatusMediaType.IMAGE
        }
    }

    private fun classifyWhatsAppCategory(
        name: String,
        relPath: String,
        mime: String
    ): ToolsFileCategory {
        val pathLower = relPath.lowercase(Locale.ROOT)
        val nameLower = name.lowercase(Locale.ROOT)
        return when {
            pathLower.contains("voice note") || nameLower.startsWith("ptt-") || nameLower.endsWith(".opus") ->
                ToolsFileCategory.VOICE_NOTES
            pathLower.contains("sticker") || nameLower.startsWith("stk-") || (nameLower.endsWith(".webp") && pathLower.contains("whatsapp")) ->
                ToolsFileCategory.STICKERS
            pathLower.contains("animated gif") || pathLower.contains("gifs") || nameLower.endsWith(".gif") ->
                ToolsFileCategory.GIFS
            pathLower.contains("database") || pathLower.contains("backup") || nameLower.contains(".crypt") || nameLower.startsWith("msgstore") || nameLower.endsWith(".db") ->
                ToolsFileCategory.DATABASE
            pathLower.contains("document") ->
                ToolsFileCategory.DOCUMENTS
            mime.startsWith("video/") || pathLower.contains("video") || nameLower.startsWith("vid-") || nameLower.endsWith(".mp4") || nameLower.endsWith(".3gp") || nameLower.endsWith(".mkv") ->
                ToolsFileCategory.VIDEOS
            mime.startsWith("audio/") || pathLower.contains("audio") || nameLower.startsWith("aud-") || nameLower.endsWith(".mp3") || nameLower.endsWith(".m4a") || nameLower.endsWith(".aac") || nameLower.endsWith(".wav") ->
                ToolsFileCategory.AUDIO
            mime.startsWith("image/") || pathLower.contains("image") || nameLower.startsWith("img-") || nameLower.endsWith(".jpg") || nameLower.endsWith(".jpeg") || nameLower.endsWith(".png") || nameLower.endsWith(".webp") ->
                ToolsFileCategory.IMAGES
            else -> ToolsFileCategory.DOCUMENTS
        }
    }

    companion object {
        private const val PREFS_NAME = "whats_saver_prefs"
        private const val KEY_STATUS_FOLDER_URI = "status_folder_uri"
        private const val KEY_WHATSAPP_FOLDER_URI = "whatsapp_folder_uri"
        private const val KEY_LARGE_FILES_FOLDER_URI = "large_files_folder_uri"
        private const val KEY_MEDIA_FOLDER_URIS = "media_folder_uris"
        private const val KEY_IMPORTED_VIDEO_URIS = "imported_video_uris"
        private const val KEY_IMPORTED_IMAGE_URIS = "imported_image_uris"
        private const val KEY_IMPORTED_APK_URIS = "imported_apk_uris"
        private const val KEY_IMPORTED_ZIP_URIS = "imported_zip_uris"
        private const val KEY_IMPORTED_PAGE_URIS = "imported_page_uris"
        private const val KEY_IMPORTED_OTHER_URIS = "imported_other_uris"
        private const val KEY_IMPORTED_INSTA_IMAGE_URIS = "imported_insta_image_uris"
        private const val KEY_IMPORTED_INSTA_VIDEO_URIS = "imported_insta_video_uris"
        private const val LARGE_FILE_THRESHOLD_BYTES = 5L * 1024L * 1024L

        fun formatStorageGb(bytes: Long): String {
            if (bytes <= 0L) return "0 GB"
            val gb = bytes.toDouble() / (1000.0 * 1000.0 * 1000.0)
            return when {
                gb >= 10.0 -> String.format(Locale.US, "%.0f GB", gb)
                gb >= 1.0 -> String.format(Locale.US, "%.1f GB", gb)
                else -> formatBytesExact(bytes)
            }
        }

        fun groupIntoAlbums(files: List<ScannedWhatsAppFile>): List<MediaAlbumGroup> {
            return files
                .groupBy { file ->
                    file.relativePath
                        .substringAfterLast('/')
                        .trim()
                        .ifBlank { "Download" }
                }
                .map { (album, list) ->
                    MediaAlbumGroup(
                        name = album,
                        files = list.sortedByDescending { it.lastModifiedMs }
                    )
                }
                .sortedByDescending { it.files.firstOrNull()?.lastModifiedMs ?: 0L }
        }

        fun formatVideoDuration(durationMs: Long): String {
            val totalSeconds = (durationMs.coerceAtLeast(0L) / 1000L).toInt()
            val hours = totalSeconds / 3600
            val minutes = (totalSeconds % 3600) / 60
            val seconds = totalSeconds % 60
            return if (hours > 0) {
                String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
            } else {
                String.format(Locale.US, "%02d:%02d", minutes, seconds)
            }
        }

        /** Hint URI for Downloads/Storage root on Android 8+ SAF picker. */
        fun suggestedLargeFilesInitialUri(): Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Uri.parse("content://com.android.externalstorage.documents/document/primary%3ADownload")
        } else {
            null
        }

        /** Hint URI for WhatsApp's .Statuses folder on Android 11+ SAF picker. */
        fun suggestedStatusesInitialUri(): Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Uri.parse("content://com.android.externalstorage.documents/document/primary%3AAndroid%2Fmedia%2Fcom.whatsapp%2FWhatsApp%2FMedia%2F.Statuses")
        } else {
            null
        }

        /** Hint URI for WhatsApp's Media folder on Android 11+ SAF picker. */
        fun suggestedWhatsAppMediaInitialUri(): Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Uri.parse("content://com.android.externalstorage.documents/document/primary%3AAndroid%2Fmedia%2Fcom.whatsapp%2FWhatsApp")
        } else {
            null
        }

        fun formatBytes(bytes: Long): String {
            if (bytes <= 0L) return "0 MB"
            return when {
                bytes < 1024L -> "$bytes byte"
                bytes < 1024L * 1024L -> String.format(Locale.US, "%d kB", bytes / 1024L)
                bytes < 1024L * 1024L * 1024L -> {
                    val mb = bytes.toFloat() / (1024f * 1024f)
                    if (mb >= 10f) String.format(Locale.US, "%.0f MB", mb)
                    else String.format(Locale.US, "%.1f MB", mb)
                }
                else -> String.format(Locale.US, "%.1f GB", bytes.toFloat() / (1024f * 1024f * 1024f))
            }
        }

        fun formatBytesSplit(bytes: Long): Pair<String, String> {
            if (bytes <= 0L) return "0" to "MB"
            return when {
                bytes < 1024L * 1024L * 1024L -> {
                    val mb = bytes.toFloat() / (1024f * 1024f)
                    val value = if (mb >= 10f || mb == 0f) String.format(Locale.US, "%.0f", mb)
                    else String.format(Locale.US, "%.1f", mb)
                    value to "MB"
                }
                else -> {
                    val gb = bytes.toFloat() / (1024f * 1024f * 1024f)
                    String.format(Locale.US, "%.1f", gb) to "GB"
                }
            }
        }

        fun formatBytesExact(bytes: Long): String {
            if (bytes <= 0L) return "0 byte"
            return when {
                bytes < 1024L -> "$bytes byte"
                bytes < 1024L * 1024L -> String.format(Locale.US, "%d kB", (bytes / 1024L).coerceAtLeast(1L))
                bytes < 1024L * 1024L * 1024L -> {
                    val mb = bytes.toFloat() / (1024f * 1024f)
                    if (mb >= 10f) String.format(Locale.US, "%.0f MB", mb)
                    else String.format(Locale.US, "%.1f MB", mb)
                }
                else -> String.format(Locale.US, "%.1f GB", bytes.toFloat() / (1024f * 1024f * 1024f))
            }
        }

        fun formatSpaceUsedSplit(bytes: Long): Pair<String, String> {
            if (bytes <= 0L) return "0" to "MB"
            return when {
                bytes < 1024L -> bytes.toString() to "byte"
                bytes < 1024L * 1024L -> (bytes / 1024L).coerceAtLeast(1L).toString() to "kB"
                bytes < 1024L * 1024L * 1024L -> {
                    val mb = bytes.toFloat() / (1024f * 1024f)
                    val value = if (mb >= 10f) String.format(Locale.US, "%.0f", mb)
                    else String.format(Locale.US, "%.1f", mb)
                    value to "MB"
                }
                else -> {
                    val gb = bytes.toFloat() / (1024f * 1024f * 1024f)
                    String.format(Locale.US, "%.1f", gb) to "GB"
                }
            }
        }

        fun formatCount(count: Int): String =
            NumberFormat.getNumberInstance(Locale.US).format(count)
    }
}
