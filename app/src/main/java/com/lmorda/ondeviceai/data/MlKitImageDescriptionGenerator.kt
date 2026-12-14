package com.lmorda.ondeviceai.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import com.google.mlkit.genai.common.DownloadCallback
import com.google.mlkit.genai.common.FeatureStatus
import com.google.mlkit.genai.common.GenAiException
import com.google.mlkit.genai.imagedescription.ImageDescriber
import com.google.mlkit.genai.imagedescription.ImageDescriberOptions
import com.google.mlkit.genai.imagedescription.ImageDescription
import com.google.mlkit.genai.imagedescription.ImageDescriptionRequest
import com.lmorda.ondeviceai.domain.ImageDescriptionGenerator
import com.lmorda.ondeviceai.domain.ModelNotReadyException
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.guava.await
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.nio.ByteBuffer
import javax.inject.Inject
import kotlin.coroutines.resume
import kotlin.math.max

private const val MAX_IMAGE_DIMENSION = 1024

class MlKitImageDescriptionGenerator @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : ImageDescriptionGenerator {

    private val describerLazy = lazy {
        // builder() without a Context throws "Missing required properties: context" in 1.0.0-beta2
        @Suppress("DEPRECATION")
        val options = ImageDescriberOptions.builder(context).build()
        ImageDescription.getClient(options)
    }
    private val describer: ImageDescriber get() = describerLazy.value

    override suspend fun warmUp() = withContext(Dispatchers.IO) {
        try {
            if (describer.checkFeatureStatus().await() == FeatureStatus.DOWNLOADABLE) {
                awaitModelDownload()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Best-effort prefetch; ignore failures here.
        }
    }

    override suspend fun describe(imageBytes: ByteArray): Result<String> = withContext(Dispatchers.Default) {
        var bitmap: Bitmap? = null
        try {
            val status = describer.checkFeatureStatus().await()
            when (status) {
                FeatureStatus.AVAILABLE -> Unit
                FeatureStatus.DOWNLOADABLE, FeatureStatus.DOWNLOADING -> return@withContext Result.failure(
                    ModelNotReadyException("Gemini Nano is still downloading (status=$status)"),
                )
                else -> return@withContext Result.failure(
                    IllegalStateException("Gemini Nano Image Description unavailable (status=$status)"),
                )
            }

            bitmap = decodeDownsampledBitmap(imageBytes, MAX_IMAGE_DIMENSION)
                ?: return@withContext Result.failure(
                    IllegalArgumentException("Failed to decode image bytes")
                )

            val request = ImageDescriptionRequest.builder(bitmap).build()
            val response = describer.runInference(request).await()
            Result.success(response.description.trim())
        } catch (e: CancellationException) {
            throw e
        } catch (e: GenAiException) {
            Result.failure(e)
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            bitmap?.recycle()
        }
    }

    private fun decodeDownsampledBitmap(bytes: ByteArray, maxDimension: Int): Bitmap? = runCatching {
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(ByteBuffer.wrap(bytes))) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val longestEdge = max(info.size.width, info.size.height)
            if (longestEdge > maxDimension) {
                val scale = maxDimension.toFloat() / longestEdge
                decoder.setTargetSize((info.size.width * scale).toInt(), (info.size.height * scale).toInt())
            }
        }
    }.getOrNull()

    private suspend fun awaitModelDownload(): Boolean = suspendCancellableCoroutine { cont ->
        describer.downloadFeature(object : DownloadCallback {
            override fun onDownloadStarted(bytesToDownload: Long) = Unit
            override fun onDownloadProgress(totalBytesDownloaded: Long) = Unit
            override fun onDownloadCompleted() {
                if (cont.isActive) cont.resume(true)
            }
            override fun onDownloadFailed(e: GenAiException) {
                if (cont.isActive) cont.resume(false)
            }
        })
    }

    override fun close() {
        if (describerLazy.isInitialized()) {
            describerLazy.value.close()
        }
    }
}
