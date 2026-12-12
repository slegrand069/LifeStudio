package com.studiostefan.lifestudio.feature.notes

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import com.studiostefan.lifestudio.core.data.NoteImageEntity
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Private image storage scoped to the currently selected LifeStudio database. */
class NoteImageStorage(context: Context, demoMode: Boolean) {
    private val resolver = context.applicationContext.contentResolver
    private val root = File(context.applicationContext.filesDir, if (demoMode) "demo/note-images" else "personal/note-images").canonicalFile

    suspend fun importAll(uris: List<Uri>): List<NoteImageEntity> = withContext(Dispatchers.IO) {
        require(uris.isNotEmpty())
        root.mkdirs()
        val completed = mutableListOf<File>()
        try {
            uris.map { uri ->
                val mime = resolver.getType(uri)?.lowercase()?.substringBefore(';')
                    ?: throw IllegalArgumentException("Le type de cette image est inconnu.")
                require(mime in supportedMimeTypes || (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && mime in heifMimeTypes)) { "Le format $mime n’est pas pris en charge sur cette version d’Android." }
                val id = UUID.randomUUID().toString()
                val extension = extensionFor(mime)
                val temp = File(root, ".$id.import")
                try {
                    val input = resolver.openInputStream(uri) ?: throw IllegalStateException("L’image sélectionnée est inaccessible.")
                    input.use { stream -> temp.outputStream().use(stream::copyTo) }
                } catch (failure: Throwable) {
                    temp.delete()
                    throw failure
                }
                try {
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeFile(temp.path, bounds)
                    require(bounds.outWidth > 0 && bounds.outHeight > 0) { "Le fichier sélectionné ne contient pas une image lisible." }
                    val size = temp.length()
                    val optimize = (bounds.outWidth.coerceAtLeast(bounds.outHeight) > MAX_EDGE || size > OPTIMIZE_THRESHOLD_BYTES) && mime != "image/gif"
                    var width = orientedWidth(bounds.outWidth, bounds.outHeight, orientation(temp))
                    var height = orientedHeight(bounds.outWidth, bounds.outHeight, orientation(temp))
                    val output: File
                    val outputMime: String
                    if (optimize) {
                        val decoded = decodeScaled(temp, bounds.outWidth, bounds.outHeight, MAX_EDGE)
                            ?: throw IllegalStateException("Impossible de décoder l’image sélectionnée.")
                        val oriented = applyOrientation(decoded, orientation(temp))
                        width = oriented.width
                        height = oriented.height
                        val transparent = hasTransparency(oriented)
                        outputMime = if (transparent) "image/png" else "image/jpeg"
                        output = File(root, "$id.${if (transparent) "png" else "jpg"}")
                        completed += output
                        FileOutputStream(output).use { stream ->
                            val format = if (transparent) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
                            check(oriented.compress(format, if (transparent) 100 else JPEG_QUALITY, stream)) { "Échec de compression de l’image." }
                        }
                        if (oriented !== decoded) decoded.recycle()
                        oriented.recycle()
                    } else {
                        output = File(root, "$id.$extension")
                        completed += output
                        if (!temp.renameTo(output)) temp.copyTo(output, overwrite = false)
                        outputMime = mime
                    }
                    temp.delete()
                    NoteImageEntity(
                        id = id,
                        relativePath = "images/${output.name}",
                        mimeType = outputMime,
                        width = width,
                        height = height,
                        byteSize = output.length()
                    )
                } finally {
                    temp.delete()
                }
            }
        } catch (failure: Throwable) {
            completed.forEach(File::delete)
            throw failure
        }
    }

    fun resolve(relativePath: String, records: List<NoteImageEntity>): File? {
        if (!SAFE_REFERENCE.matches(relativePath)) return null
        records.firstOrNull { it.relativePath == relativePath } ?: return null
        val candidate = File(root, relativePath.removePrefix("images/")).canonicalFile
        if (candidate.parentFile != root || !candidate.isFile) return null
        return candidate
    }

    fun delete(entity: NoteImageEntity) {
        if (!SAFE_REFERENCE.matches(entity.relativePath)) return
        File(root, entity.relativePath.removePrefix("images/")).canonicalFile.takeIf { it.parentFile == root }?.delete()
    }

    /** Private directory for the portable backup engine; callers still validate every child path. */
    fun storageDirectory(): File = root

    /** Temporary imports never have Markdown references and are safe to remove after a process interruption. */
    suspend fun cleanupInterruptedImports() = withContext(Dispatchers.IO) {
        root.listFiles()?.filter { it.isFile && it.name.endsWith(".import") }?.forEach(File::delete)
    }

    /** A finalized file is safe to remove only when its relative path has no Room metadata row. */
    suspend fun cleanupUntrackedFiles(records: List<NoteImageEntity>) = withContext(Dispatchers.IO) {
        val known = records.mapTo(mutableSetOf()) { it.relativePath }
        root.listFiles()?.filter { file ->
            file.isFile && SAFE_REFERENCE.matches("images/${file.name}") && "images/${file.name}" !in known
        }?.forEach(File::delete)
    }

    suspend fun decodeForDisplay(file: File, targetWidthPx: Int): Bitmap? = withContext(Dispatchers.IO) {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null
        var sample = 1
        val target = targetWidthPx.coerceAtLeast(1)
        while (bounds.outWidth / sample > target * 2 || bounds.outHeight / sample > target * 3) sample *= 2
        val decoded = BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }) ?: return@withContext null
        applyOrientation(decoded, orientation(file))
    }

    /** Only images outside saved notes and the caller's live/undo drafts are eligible for removal. */
    suspend fun removeUnused(
        entities: List<NoteImageEntity>,
        savedMarkdown: List<String>,
        liveMarkdown: List<String>
    ): List<String> = withContext(Dispatchers.IO) {
        val referenced = (savedMarkdown + liveMarkdown).flatMapTo(mutableSetOf(), ::references)
        entities.filter { it.relativePath !in referenced }.onEach(::delete).map { it.id }
    }

    fun references(markdown: String): List<String> = IMAGE_REFERENCE.findAll(markdown).map { it.groupValues[1] }.toList()

    private fun orientation(file: File): Int = runCatching { ExifInterface(file.path).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL) }
        .getOrDefault(ExifInterface.ORIENTATION_NORMAL)

    private fun decodeScaled(file: File, width: Int, height: Int, maxEdge: Int): Bitmap? {
        var sample = 1
        while (width / sample > maxEdge || height / sample > maxEdge) sample *= 2
        return BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = sample; inPreferredConfig = Bitmap.Config.ARGB_8888 })
    }

    private fun applyOrientation(source: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.setScale(-1f, 1f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.setRotate(180f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.setScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> { matrix.setRotate(90f); matrix.postScale(-1f, 1f) }
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.setRotate(90f)
            ExifInterface.ORIENTATION_TRANSVERSE -> { matrix.setRotate(-90f); matrix.postScale(-1f, 1f) }
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.setRotate(-90f)
            else -> return source
        }
        return Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
    }

    private fun hasTransparency(bitmap: Bitmap): Boolean {
        if (!bitmap.hasAlpha()) return false
        val row = IntArray(bitmap.width)
        for (y in 0 until bitmap.height) {
            bitmap.getPixels(row, 0, bitmap.width, 0, y, bitmap.width, 1)
            if (row.any { (it ushr 24) != 0xff }) return true
        }
        return false
    }

    private fun orientedWidth(width: Int, height: Int, orientation: Int) = if (orientation in setOf(5, 6, 7, 8)) height else width
    private fun orientedHeight(width: Int, height: Int, orientation: Int) = if (orientation in setOf(5, 6, 7, 8)) width else height
    private fun extensionFor(mime: String) = when (mime) {
        "image/jpeg" -> "jpg"
        "image/png" -> "png"
        "image/webp" -> "webp"
        "image/gif" -> "gif"
        "image/heic", "image/heif" -> "heic"
        else -> error("Type non pris en charge: $mime")
    }

    companion object {
        const val MAX_EDGE = 2560
        const val OPTIMIZE_THRESHOLD_BYTES = 8L * 1024 * 1024
        const val JPEG_QUALITY = 86
        val supportedMimeTypes = setOf("image/jpeg", "image/png", "image/webp", "image/gif")
        val heifMimeTypes = setOf("image/heic", "image/heif")
        val SAFE_REFERENCE = Regex("^images/[0-9a-fA-F-]{36}\\.(?:jpg|png|webp|gif|heic)$")
        val IMAGE_REFERENCE = Regex("!\\[[^\\]]*]\\((images/[0-9a-fA-F-]{36}\\.(?:jpg|png|webp|gif|heic))\\)")
    }
}
