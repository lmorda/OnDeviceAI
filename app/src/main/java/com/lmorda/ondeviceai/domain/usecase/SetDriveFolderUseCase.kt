package com.lmorda.ondeviceai.domain.usecase

import com.lmorda.ondeviceai.domain.CaptureExporter
import com.lmorda.ondeviceai.domain.SaveResult
import javax.inject.Inject

class SetDriveFolderUseCase @Inject constructor(
    private val captureExporter: CaptureExporter,
    private val exportCaptures: ExportCapturesUseCase,
) {
    suspend operator fun invoke(treeUri: String): SaveResult =
        runCatchingLogged("Setting Drive folder failed") { captureExporter.setDestination(treeUri) }
            .fold(onSuccess = { exportCaptures() }, onFailure = { SaveResult.Failed })
}
