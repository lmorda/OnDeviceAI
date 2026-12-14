package com.lmorda.ondeviceai.domain.usecase

import com.lmorda.ondeviceai.domain.CaptureRepository
import com.lmorda.ondeviceai.domain.SaveResult
import com.lmorda.ondeviceai.domain.Verdict
import javax.inject.Inject

class SetVerdictUseCase @Inject constructor(
    private val captureRepository: CaptureRepository,
    private val exportCaptures: ExportCapturesUseCase,
) {
    suspend operator fun invoke(captureId: Long, verdict: Verdict): SaveResult =
        runCatchingLogged("Saving verdict failed") { captureRepository.setVerdict(captureId, verdict) }
            .fold(onSuccess = { exportCaptures() }, onFailure = { SaveResult.Failed })
}
