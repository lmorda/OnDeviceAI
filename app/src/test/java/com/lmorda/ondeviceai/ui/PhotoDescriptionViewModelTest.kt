package com.lmorda.ondeviceai.ui

import com.lmorda.ondeviceai.domain.ModelNotReadyException
import com.lmorda.ondeviceai.domain.Verdict
import com.lmorda.ondeviceai.domain.usecase.DescribePhotoUseCase
import com.lmorda.ondeviceai.domain.usecase.ExportCapturesUseCase
import com.lmorda.ondeviceai.domain.usecase.IsDriveFolderSetUseCase
import com.lmorda.ondeviceai.domain.usecase.SaveCaptureUseCase
import com.lmorda.ondeviceai.domain.usecase.SetDriveFolderUseCase
import com.lmorda.ondeviceai.domain.usecase.SetVerdictUseCase
import com.lmorda.ondeviceai.fakes.FakeCaptureExporter
import com.lmorda.ondeviceai.fakes.FakeCaptureRepository
import com.lmorda.ondeviceai.fakes.FakeImageDescriptionGenerator
import com.lmorda.ondeviceai.fakes.FakePhotoReader
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private const val PHOTO_URI = "content://photos/capture.jpg"

@OptIn(ExperimentalCoroutinesApi::class)
class PhotoDescriptionViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val generator = FakeImageDescriptionGenerator()
    private val repository = FakeCaptureRepository()
    private val exporter = FakeCaptureExporter()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(): PhotoDescriptionViewModel {
        val photoReader = FakePhotoReader()
        val exportCaptures = ExportCapturesUseCase(repository, exporter)
        return PhotoDescriptionViewModel(
            imageDescriber = generator,
            describePhoto = DescribePhotoUseCase(photoReader, generator),
            saveCapture = SaveCaptureUseCase(photoReader, repository, exportCaptures),
            setVerdict = SetVerdictUseCase(repository, exportCaptures),
            setDriveFolder = SetDriveFolderUseCase(exporter, exportCaptures),
            isDriveFolderSet = IsDriveFolderSetUseCase(exporter),
        )
    }

    @Test
    fun `loads the Drive folder state on start`() = runTest(dispatcher) {
        exporter.destination = "content://tree/folder"

        val viewModel = createViewModel()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isDriveFolderSet)
    }

    @Test
    fun `describes, saves and exports a photo when a Drive folder is set`() = runTest(dispatcher) {
        exporter.destination = "content://tree/folder"
        val viewModel = createViewModel()

        viewModel.onPhotoCaptured(PHOTO_URI)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("A white pickup truck", state.autoDescription)
        assertEquals(SaveStatus.SavedToDrive, state.saveStatus)
        assertEquals(1L, state.reviewableCaptureId)
        assertEquals(1, exporter.exports.size)
        assertFalse(state.isBusy)
    }

    @Test
    fun `saves on device when no Drive folder is set`() = runTest(dispatcher) {
        val viewModel = createViewModel()

        viewModel.onPhotoCaptured(PHOTO_URI)
        advanceUntilIdle()

        assertEquals(SaveStatus.SavedOnDevice, viewModel.uiState.value.saveStatus)
        assertTrue(exporter.exports.isEmpty())
    }

    @Test
    fun `saves an undescribed photo and keeps verdicts disabled when the description fails`() =
        runTest(dispatcher) {
            generator.result = Result.failure(IllegalStateException("inference failed"))
            val viewModel = createViewModel()

            viewModel.onPhotoCaptured(PHOTO_URI)
            advanceUntilIdle()

            val state = viewModel.uiState.value
            assertTrue(state.descriptionFailed)
            assertEquals(SaveStatus.SavedOnDevice, state.saveStatus)
            assertNull(state.reviewableCaptureId)
            assertEquals("inference failed", state.descriptionError)
            assertNull(repository.captures.single().description)
            assertEquals("inference failed", repository.captures.single().errorMessage)
        }

    @Test
    fun `does not save the photo while the model is still downloading`() = runTest(dispatcher) {
        generator.result = Result.failure(ModelNotReadyException("downloading"))
        val viewModel = createViewModel()

        viewModel.onPhotoCaptured(PHOTO_URI)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.isModelDownloading)
        assertFalse(state.descriptionFailed)
        assertEquals(SaveStatus.None, state.saveStatus)
        assertTrue(repository.captures.isEmpty())
    }

    @Test
    fun `marks the verdict and exports the log again`() = runTest(dispatcher) {
        exporter.destination = "content://tree/folder"
        val viewModel = createViewModel()
        viewModel.onPhotoCaptured(PHOTO_URI)
        advanceUntilIdle()

        viewModel.onVerdict(Verdict.Failed)
        advanceUntilIdle()

        assertEquals(Verdict.Failed, viewModel.uiState.value.verdict)
        assertEquals(SaveStatus.SavedToDrive, viewModel.uiState.value.saveStatus)
        assertEquals(Verdict.Failed, exporter.exports.last().single().verdict)
    }

    @Test
    fun `ignores a second verdict while the first one is still saving`() = runTest(dispatcher) {
        exporter.destination = "content://tree/folder"
        val viewModel = createViewModel()
        viewModel.onPhotoCaptured(PHOTO_URI)
        advanceUntilIdle()
        val gate = CompletableDeferred<Unit>()
        exporter.exportGate = gate

        viewModel.onVerdict(Verdict.Failed)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.isBusy)
        viewModel.onVerdict(Verdict.Passed)
        gate.complete(Unit)
        advanceUntilIdle()

        assertEquals(Verdict.Failed, viewModel.uiState.value.verdict)
        assertEquals(Verdict.Failed, repository.captures.single().verdict)
        assertFalse(viewModel.uiState.value.isBusy)
    }

    @Test
    fun `ignores a new photo while the previous one is still saving`() = runTest(dispatcher) {
        exporter.destination = "content://tree/folder"
        exporter.exportGate = CompletableDeferred()
        val viewModel = createViewModel()
        viewModel.onPhotoCaptured(PHOTO_URI)
        advanceUntilIdle()

        viewModel.onPhotoCaptured(PHOTO_URI)
        advanceUntilIdle()

        assertEquals(1, repository.captures.size)
        assertEquals(SaveStatus.Saving, viewModel.uiState.value.saveStatus)
    }

    @Test
    fun `reports a failed save when the export throws`() = runTest(dispatcher) {
        exporter.destination = "content://tree/folder"
        exporter.exportError = IllegalStateException("Drive unavailable")
        val viewModel = createViewModel()

        viewModel.onPhotoCaptured(PHOTO_URI)
        advanceUntilIdle()

        assertEquals(SaveStatus.Failed, viewModel.uiState.value.saveStatus)
        assertEquals(1L, viewModel.uiState.value.reviewableCaptureId)
    }

    @Test
    fun `picking a Drive folder exports the existing captures`() = runTest(dispatcher) {
        val viewModel = createViewModel()
        viewModel.onPhotoCaptured(PHOTO_URI)
        advanceUntilIdle()

        viewModel.onDriveFolderPicked("content://tree/folder")
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.isDriveFolderSet)
        assertEquals(SaveStatus.SavedToDrive, state.saveStatus)
        assertEquals(1, exporter.exports.single().size)
    }
}
