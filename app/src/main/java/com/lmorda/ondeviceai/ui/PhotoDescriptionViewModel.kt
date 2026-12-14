package com.lmorda.ondeviceai.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lmorda.ondeviceai.domain.ImageDescriptionGenerator
import com.lmorda.ondeviceai.domain.ModelNotReadyException
import com.lmorda.ondeviceai.domain.SaveResult
import com.lmorda.ondeviceai.domain.Verdict
import com.lmorda.ondeviceai.domain.errorMessage
import com.lmorda.ondeviceai.domain.usecase.DescribePhotoUseCase
import com.lmorda.ondeviceai.domain.usecase.IsDriveFolderSetUseCase
import com.lmorda.ondeviceai.domain.usecase.SaveCaptureUseCase
import com.lmorda.ondeviceai.domain.usecase.SetDriveFolderUseCase
import com.lmorda.ondeviceai.domain.usecase.SetVerdictUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PhotoDescriptionViewModel @Inject constructor(
    private val imageDescriber: ImageDescriptionGenerator,
    private val describePhoto: DescribePhotoUseCase,
    private val saveCapture: SaveCaptureUseCase,
    private val setVerdict: SetVerdictUseCase,
    private val setDriveFolder: SetDriveFolderUseCase,
    private val isDriveFolderSet: IsDriveFolderSetUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(PhotoDescriptionUiState())
    val uiState: StateFlow<PhotoDescriptionUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val folderSet = isDriveFolderSet()
            _uiState.update { it.copy(isDriveFolderSet = folderSet) }
        }
        viewModelScope.launch {
            imageDescriber.warmUp()
        }
    }

    fun onPhotoCaptured(photoUri: String) {
        if (_uiState.value.isBusy) return
        _uiState.update {
            PhotoDescriptionUiState(isDriveFolderSet = it.isDriveFolderSet, isGeneratingDescription = true)
        }
        viewModelScope.launch {
            describePhoto(photoUri)
                .onSuccess { description ->
                    _uiState.update {
                        it.copy(
                            isGeneratingDescription = false,
                            autoDescription = description,
                            saveStatus = SaveStatus.Saving,
                        )
                    }
                    save(photoUri, description = description, errorMessage = null)
                }
                .onFailure { e ->
                    if (e is ModelNotReadyException) {
                        _uiState.update { it.copy(isGeneratingDescription = false, isModelDownloading = true) }
                    } else {
                        val errorMessage = e.errorMessage()
                        _uiState.update {
                            it.copy(
                                isGeneratingDescription = false,
                                descriptionFailed = true,
                                descriptionError = errorMessage,
                                saveStatus = SaveStatus.Saving,
                            )
                        }
                        save(photoUri, description = null, errorMessage = errorMessage)
                    }
                }
        }
    }

    fun onDriveFolderPicked(treeUri: String) {
        if (_uiState.value.isBusy) return
        _uiState.update { it.copy(isSettingDriveFolder = true) }
        viewModelScope.launch {
            val result = setDriveFolder(treeUri)
            val folderSet = isDriveFolderSet()
            _uiState.update {
                it.copy(
                    isSettingDriveFolder = false,
                    isDriveFolderSet = folderSet,
                    saveStatus = if (it.saveStatus == SaveStatus.None) SaveStatus.None else result.toSaveStatus(),
                )
            }
        }
    }

    fun onVerdict(verdict: Verdict) {
        val state = _uiState.value
        val captureId = state.reviewableCaptureId ?: return
        if (state.isBusy) return
        _uiState.update { it.copy(verdict = verdict, saveStatus = SaveStatus.Saving) }
        viewModelScope.launch {
            val result = setVerdict(captureId, verdict)
            _uiState.update { it.copy(saveStatus = result.toSaveStatus()) }
        }
    }

    private suspend fun save(photoUri: String, description: String?, errorMessage: String?) {
        val saved = saveCapture(photoUri, description, errorMessage)
        _uiState.update {
            it.copy(
                saveStatus = saved.result.toSaveStatus(),
                reviewableCaptureId = saved.captureId.takeIf { description != null },
            )
        }
    }

    private fun SaveResult.toSaveStatus(): SaveStatus = when (this) {
        SaveResult.SavedOnDevice -> SaveStatus.SavedOnDevice
        SaveResult.SavedToDrive -> SaveStatus.SavedToDrive
        SaveResult.Failed -> SaveStatus.Failed
    }

    override fun onCleared() {
        imageDescriber.close()
    }
}
