package com.lmorda.ondeviceai.domain.usecase

import com.lmorda.ondeviceai.domain.CaptureExporter
import javax.inject.Inject

class IsDriveFolderSetUseCase @Inject constructor(
    private val captureExporter: CaptureExporter,
) {
    suspend operator fun invoke(): Boolean = captureExporter.hasDestination()
}
