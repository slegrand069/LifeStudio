package com.studiostefan.lifestudio

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.MediaStore
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.studiostefan.lifestudio.feature.notes.NoteImageStorage
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NoteImageStorageTest {
    @Test fun importCopiesGalleryImageIntoPrivateStorageAndOptimizesOversizedDimensions() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val resolver = context.contentResolver
        val uri = createGalleryImage(context, "life04b-import-test.png", 3000, 1000)
        val storage = NoteImageStorage(context, demoMode = false)
        val demoStorage = NoteImageStorage(context, demoMode = true)
        var imported: com.studiostefan.lifestudio.core.data.NoteImageEntity? = null
        var demoImported: com.studiostefan.lifestudio.core.data.NoteImageEntity? = null
        try {
            val personalImage = storage.importAll(listOf(uri)).single()
            imported = personalImage
            val file = storage.resolve(personalImage.relativePath, listOf(personalImage))
            assertNotNull(file)
            assertTrue(file!!.isFile)
            assertTrue(personalImage.width <= NoteImageStorage.MAX_EDGE)
            assertEquals(3, personalImage.width / personalImage.height)
            assertEquals("image/jpeg", personalImage.mimeType)
            assertTrue(personalImage.relativePath.startsWith("images/"))
            assertTrue("The original gallery item must remain available", resolver.openInputStream(uri)?.use { it.read() >= 0 } == true)
            val demoImage = demoStorage.importAll(listOf(uri)).single()
            demoImported = demoImage
            val demoFile = demoStorage.resolve(demoImage.relativePath, listOf(demoImage))
            assertNotNull(demoFile)
            assertTrue(file.parentFile != demoFile!!.parentFile)
        } finally {
            imported?.let(storage::delete)
            demoImported?.let(demoStorage::delete)
            resolver.delete(uri, null, null)
        }
    }

    @Test fun failedMultipleImportRollsBackFilesAlreadyCopied() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val resolver = context.contentResolver
        val uri = createGalleryImage(context, "life04b-import-rollback.png", 80, 40)
        val invalid = Uri.parse("content://com.studiostefan.lifestudio.test/no-such-image")
        val storage = NoteImageStorage(context, demoMode = false)
        val root = File(context.filesDir, "personal/note-images")
        val before = root.listFiles().orEmpty().map { it.name }.toSet()
        try {
            val result = runCatching { storage.importAll(listOf(uri, invalid)) }
            assertTrue(result.isFailure)
            assertEquals(before, root.listFiles().orEmpty().map { it.name }.toSet())
            assertNotNull(resolver.openInputStream(uri)?.use { it.read() })
        } finally {
            root.listFiles().orEmpty().filter { it.name !in before }.forEach(File::delete)
            resolver.delete(uri, null, null)
        }
    }

    @Test fun oversizedTransparentPngKeepsItsAlphaChannel() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val resolver = context.contentResolver
        val uri = createGalleryImage(context, "life04b-alpha-test.png", 3000, 1000, android.graphics.Color.TRANSPARENT)
        val storage = NoteImageStorage(context, demoMode = false)
        var imported: com.studiostefan.lifestudio.core.data.NoteImageEntity? = null
        try {
            val image = storage.importAll(listOf(uri)).single()
            imported = image
            val file = requireNotNull(storage.resolve(image.relativePath, listOf(image)))
            assertEquals("image/png", image.mimeType)
            val decoded = BitmapFactory.decodeFile(file.path)
            assertEquals(0, android.graphics.Color.alpha(decoded.getPixel(0, 0)))
            decoded.recycle()
        } finally {
            imported?.let(storage::delete)
            resolver.delete(uri, null, null)
        }
    }

    private fun createGalleryImage(context: Context, name: String, width: Int, height: Int, color: Int = android.graphics.Color.GREEN): Uri {
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, name)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/LifeStudio-LIFE04B-Test")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val uri = requireNotNull(context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values))
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(color)
        context.contentResolver.openOutputStream(uri)?.use { check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
        bitmap.recycle()
        context.contentResolver.update(uri, ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }, null, null)
        return uri
    }
}
