package com.lmorda.ondeviceai.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import com.lmorda.ondeviceai.domain.Capture
import com.lmorda.ondeviceai.domain.CaptureRepository
import com.lmorda.ondeviceai.domain.Verdict
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer
import javax.inject.Inject
import kotlin.math.max

private const val MAX_SAVED_DIMENSION = 1280
private const val JPEG_QUALITY = 80

class LocalCaptureRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : CaptureRepository {

    private val directory: File get() = File(context.filesDir, "captures").apply { mkdirs() }

    override suspend fun save(
        imageBytes: ByteArray,
        description: String?,
        errorMessage: String?,
    ): Capture = withContext(Dispatchers.IO) {
        val timestamp = System.currentTimeMillis()
        val photo = File(directory, "$timestamp.jpg")
        val source = ImageDecoder.createSource(ByteBuffer.wrap(imageBytes))
        val bitmap = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val longestEdge = max(info.size.width, info.size.height)
            if (longestEdge > MAX_SAVED_DIMENSION) {
                val scale = MAX_SAVED_DIMENSION.toFloat() / longestEdge
                decoder.setTargetSize((info.size.width * scale).toInt(), (info.size.height * scale).toInt())
            }
        }
        photo.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, it) }
        bitmap.recycle()
        description?.let { File(directory, "$timestamp.txt").writeText(it) }
        errorMessage?.let { File(directory, "$timestamp.error").writeText(it) }
        Capture(timestampMillis = timestamp, photo = photo, description = description, errorMessage = errorMessage)
    }

    override suspend fun setVerdict(timestampMillis: Long, verdict: Verdict) = withContext(Dispatchers.IO) {
        File(directory, "$timestampMillis.verdict").writeText(verdict.name)
    }

    override suspend fun all(): List<Capture> = withContext(Dispatchers.IO) {
        directory.listFiles { file -> file.extension == "jpg" }
            .orEmpty()
            .mapNotNull { photo ->
                val timestamp = photo.nameWithoutExtension.toLongOrNull() ?: return@mapNotNull null
                val text = File(directory, "$timestamp.txt").takeIf { it.exists() }?.readText()
                val error = File(directory, "$timestamp.error").takeIf { it.exists() }?.readText()
                val verdict = File(directory, "$timestamp.verdict").takeIf { it.exists() }?.readText()
                    ?.let { name -> Verdict.entries.firstOrNull { it.name == name } }
                Capture(
                    timestampMillis = timestamp,
                    photo = photo,
                    description = text,
                    errorMessage = error,
                    verdict = verdict,
                )
            }
            .sortedByDescending { it.timestampMillis }
    }
}
