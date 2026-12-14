package com.lmorda.ondeviceai.ui

import com.lmorda.ondeviceai.domain.Verdict

data class PhotoDescriptionUiState(
    val isGeneratingDescription: Boolean = false,
    val isModelDownloading: Boolean = false,
    val autoDescription: String? = null,
    val descriptionFailed: Boolean = false,
    val descriptionError: String? = null,
    val saveStatus: SaveStatus = SaveStatus.None,
    val isDriveFolderSet: Boolean = false,
    val isSettingDriveFolder: Boolean = false,
    val reviewableCaptureId: Long? = null,
    val verdict: Verdict? = null,
) {
    val isBusy: Boolean
        get() = isGeneratingDescription || isSettingDriveFolder || saveStatus == SaveStatus.Saving
}
