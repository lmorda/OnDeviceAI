package com.lmorda.ondeviceai.domain.usecase

import com.lmorda.ondeviceai.domain.CaptureRepository
import com.lmorda.ondeviceai.domain.PhotoReader
import com.lmorda.ondeviceai.domain.SaveResult
import com.lmorda.ondeviceai.domain.SavedCapture
import javax.inject.Inject

class SaveCaptureUseCase @Inject constructor(
    private val photoReader: PhotoReader,
    private val captureRepository: CaptureRepository,
    private val exportCaptures: ExportCapturesUseCase,
) {
    suspend operator fun invoke(photoUri: String, description: String?, errorMessage: String?): SavedCapture {
        val capture = runCatchingLogged("Saving capture failed") {
            captureRepository.save(photoReader.read(photoUri), description, errorMessage)
        }.getOrElse { return SavedCapture(captureId = null, result = SaveResult.Failed) }
        return SavedCapture(captureId = capture.timestampMillis, result = exportCaptures())
    }
}
