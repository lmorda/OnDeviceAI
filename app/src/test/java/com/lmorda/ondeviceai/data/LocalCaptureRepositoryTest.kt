package com.lmorda.ondeviceai.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.test.core.app.ApplicationProvider
import com.lmorda.ondeviceai.domain.Verdict
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LocalCaptureRepositoryTest {

    private val repository = LocalCaptureRepository(ApplicationProvider.getApplicationContext())

    @Test
    fun `saves a described photo and reads it back with its verdict`() = runTest {
        val saved = repository.save(
            jpegBytes(width = 2000, height = 1000),
            description = "A red truck",
            errorMessage = null,
        )

        repository.setVerdict(saved.timestampMillis, Verdict.Passed)

        val capture = repository.all().single()
        assertEquals(saved.timestampMillis, capture.timestampMillis)
        assertEquals("A red truck", capture.description)
        assertEquals(Verdict.Passed, capture.verdict)
        assertTrue(capture.photo.exists())
    }

    @Test
    fun `saves an undescribed photo with its error and no verdict`() = runTest {
        repository.save(jpegBytes(width = 100, height = 100), description = null, errorMessage = "Blocked")

        val capture = repository.all().single()
        assertNull(capture.description)
        assertEquals("Blocked", capture.errorMessage)
        assertNull(capture.verdict)
    }

    @Test
    fun `downscales a large photo before saving it`() = runTest {
        val saved = repository.save(
            jpegBytes(width = 2560, height = 1920),
            description = "A blue van",
            errorMessage = null,
        )

        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(saved.photo.path, options)
        assertEquals(1280, options.outWidth)
        assertEquals(960, options.outHeight)
    }

    private fun jpegBytes(width: Int, height: Int): ByteArray {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        return ByteArrayOutputStream()
            .also { bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it) }
            .toByteArray()
    }
}
