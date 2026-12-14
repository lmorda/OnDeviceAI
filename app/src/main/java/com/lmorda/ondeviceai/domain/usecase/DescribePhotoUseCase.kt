package com.lmorda.ondeviceai.domain.usecase

import android.util.Log
import com.lmorda.ondeviceai.domain.ImageDescriptionGenerator
import com.lmorda.ondeviceai.domain.ModelNotReadyException
import com.lmorda.ondeviceai.domain.PhotoReader
import javax.inject.Inject

class DescribePhotoUseCase @Inject constructor(
    private val photoReader: PhotoReader,
    private val imageDescriber: ImageDescriptionGenerator,
) {
    suspend operator fun invoke(photoUri: String): Result<String> {
        val imageBytes = runCatchingLogged("Reading photo failed") { photoReader.read(photoUri) }
            .getOrElse { return Result.failure(it) }
        return imageDescriber.describe(imageBytes).onFailure { e ->
            if (e !is ModelNotReadyException) Log.w(LOG_TAG, "Describing photo failed", e)
        }
    }
}
