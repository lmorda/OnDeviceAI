package com.lmorda.ondeviceai.domain.usecase

import com.lmorda.ondeviceai.domain.CaptureExporter
import com.lmorda.ondeviceai.domain.CaptureRepository
import com.lmorda.ondeviceai.domain.SaveResult
import javax.inject.Inject

class ExportCapturesUseCase @Inject constructor(
    private val captureRepository: CaptureRepository,
    private val captureExporter: CaptureExporter,
) {
    suspend operator fun invoke(): SaveResult = runCatchingLogged("Exporting to Drive failed") {
        if (captureExporter.hasDestination()) {
            captureExporter.export(captureRepository.all())
            SaveResult.SavedToDrive
        } else {
            SaveResult.SavedOnDevice
        }
    }.getOrDefault(SaveResult.Failed)
}
