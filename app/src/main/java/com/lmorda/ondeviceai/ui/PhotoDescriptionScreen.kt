package com.lmorda.ondeviceai.ui

import android.content.Context
import android.graphics.ImageDecoder
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LargeFloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lmorda.ondeviceai.R
import com.lmorda.ondeviceai.domain.Verdict
import com.lmorda.ondeviceai.theme.OnDeviceAITheme
import com.lmorda.ondeviceai.theme.PassedGreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun PhotoDescriptionScreen(
    modifier: Modifier = Modifier,
    viewModel: PhotoDescriptionViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val photoUri = remember { photoUri(context) }
    var captureCount by rememberSaveable { mutableIntStateOf(0) }

    val photo by produceState<ImageBitmap?>(initialValue = null, captureCount) {
        if (captureCount > 0) value = withContext(Dispatchers.IO) { loadBitmap(context, photoUri) }
    }

    val takePicture = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { saved ->
        if (!saved) return@rememberLauncherForActivityResult
        captureCount++
        viewModel.onPhotoCaptured(photoUri.toString())
    }

    val pickDriveFolder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        uri?.let { viewModel.onDriveFolderPicked(it.toString()) }
    }

    PhotoDescriptionContent(
        uiState = uiState,
        photo = photo,
        onTakePicture = { takePicture.launch(photoUri) },
        onPickDriveFolder = { pickDriveFolder.launch(null) },
        onVerdict = viewModel::onVerdict,
        modifier = modifier,
    )
}

@Composable
private fun PhotoDescriptionContent(
    uiState: PhotoDescriptionUiState,
    photo: ImageBitmap?,
    onTakePicture: () -> Unit,
    onPickDriveFolder: () -> Unit,
    onVerdict: (Verdict) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
    ) {
        Header(
            isDriveFolderSet = uiState.isDriveFolderSet,
            enabled = !uiState.isBusy,
            onPickDriveFolder = onPickDriveFolder,
        )
        PhotoCard(
            photo = photo,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(top = 20.dp, bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DescriptionSection(uiState)
            }
            Row(
                modifier = Modifier.padding(top = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(28.dp),
            ) {
                VerdictButton(
                    verdict = Verdict.Failed,
                    selected = uiState.verdict == Verdict.Failed,
                    enabled = uiState.reviewableCaptureId != null && !uiState.isBusy,
                    onClick = { onVerdict(Verdict.Failed) },
                )
                CameraButton(enabled = !uiState.isBusy, onClick = onTakePicture)
                VerdictButton(
                    verdict = Verdict.Passed,
                    selected = uiState.verdict == Verdict.Passed,
                    enabled = uiState.reviewableCaptureId != null && !uiState.isBusy,
                    onClick = { onVerdict(Verdict.Passed) },
                )
            }
        }
    }
}

@Composable
private fun VerdictButton(
    verdict: Verdict,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val accent = when (verdict) {
        Verdict.Passed -> PassedGreen
        Verdict.Failed -> MaterialTheme.colorScheme.error
    }
    val (iconRes, labelRes) = when (verdict) {
        Verdict.Passed -> R.drawable.ic_check to R.string.mark_passed
        Verdict.Failed -> R.drawable.ic_close to R.string.mark_failed
    }
    val icon: @Composable () -> Unit = {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = stringResource(labelRes),
            modifier = Modifier.size(28.dp),
        )
    }
    val modifier = Modifier.size(64.dp)
    if (selected) {
        FilledIconButton(
            onClick = onClick,
            enabled = enabled,
            modifier = modifier,
            colors = IconButtonDefaults.filledIconButtonColors(containerColor = accent, contentColor = Color.White),
            content = icon,
        )
    } else {
        OutlinedIconButton(
            onClick = onClick,
            enabled = enabled,
            modifier = modifier,
            border = BorderStroke(2.dp, if (enabled) accent else accent.copy(alpha = 0.3f)),
            colors = IconButtonDefaults.outlinedIconButtonColors(contentColor = accent),
            content = icon,
        )
    }
}

@Composable
private fun CameraButton(enabled: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    LargeFloatingActionButton(
        onClick = { if (enabled) onClick() },
        containerColor = if (enabled) colors.primaryContainer else colors.onSurface.copy(alpha = 0.12f),
        contentColor = if (enabled) colors.onPrimaryContainer else colors.onSurface.copy(alpha = 0.38f),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_photo_camera),
            contentDescription = stringResource(R.string.take_picture),
            modifier = Modifier.size(36.dp),
        )
    }
}

@Composable
private fun Header(isDriveFolderSet: Boolean, enabled: Boolean, onPickDriveFolder: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.weight(1f),
        )
        FilledTonalButton(onClick = onPickDriveFolder, enabled = enabled) {
            Text(
                text = stringResource(
                    if (isDriveFolderSet) R.string.folder_set else R.string.choose_folder,
                ),
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

@Composable
private fun PhotoCard(photo: ImageBitmap?, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center,
    ) {
        if (photo != null) {
            Image(
                bitmap = photo,
                contentDescription = stringResource(R.string.captured_photo),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Text(
                text = stringResource(R.string.photo_placeholder),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(32.dp),
            )
        }
    }
}

@Composable
private fun DescriptionSection(uiState: PhotoDescriptionUiState) {
    when {
        uiState.isGeneratingDescription -> AnalyzingIndicator()
        uiState.isModelDownloading -> Text(
            text = stringResource(R.string.model_downloading),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        uiState.descriptionFailed -> {
            Text(
                text = stringResource(R.string.description_failed),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.error,
            )
            uiState.descriptionError?.let { error ->
                Text(
                    text = error,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            SaveStatusText(uiState.saveStatus)
        }
        uiState.autoDescription != null -> {
            Text(
                text = stringResource(R.string.description_label),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = uiState.autoDescription,
                style = MaterialTheme.typography.bodyLarge,
            )
            uiState.verdict?.let { verdict ->
                Text(
                    text = stringResource(
                        if (verdict == Verdict.Passed) R.string.verdict_passed else R.string.verdict_failed,
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (verdict == Verdict.Passed) PassedGreen else MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            SaveStatusText(uiState.saveStatus)
        }
    }
}

@Composable
private fun AnalyzingIndicator() {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 3.dp)
        Column {
            Text(
                text = stringResource(R.string.analyzing_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = stringResource(R.string.analyzing_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SaveStatusText(status: SaveStatus) {
    val (textRes, color) = when (status) {
        SaveStatus.None -> return
        SaveStatus.Saving -> R.string.save_saving to MaterialTheme.colorScheme.onSurfaceVariant
        SaveStatus.SavedOnDevice -> R.string.save_on_device to MaterialTheme.colorScheme.onSurfaceVariant
        SaveStatus.SavedToDrive -> R.string.save_to_folder to MaterialTheme.colorScheme.primary
        SaveStatus.Failed -> R.string.save_failed to MaterialTheme.colorScheme.error
    }
    Text(
        text = stringResource(textRes),
        style = MaterialTheme.typography.labelMedium,
        color = color,
        modifier = Modifier.padding(top = 4.dp),
    )
}

private fun photoUri(context: Context): Uri {
    val file = File(context.cacheDir, "photos/capture.jpg").apply { parentFile?.mkdirs() }
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
}

private fun loadBitmap(context: Context, uri: Uri): ImageBitmap? = runCatching {
    ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, info, _ ->
        val longestEdge = maxOf(info.size.width, info.size.height)
        if (longestEdge > MAX_PREVIEW_DIMENSION) {
            val scale = MAX_PREVIEW_DIMENSION.toFloat() / longestEdge
            decoder.setTargetSize((info.size.width * scale).toInt(), (info.size.height * scale).toInt())
        }
    }.asImageBitmap()
}.getOrNull()

private const val MAX_PREVIEW_DIMENSION = 2048

@Preview(showBackground = true)
@Composable
private fun PhotoDescriptionContentPreview() {
    OnDeviceAITheme {
        PhotoDescriptionContent(
            uiState = PhotoDescriptionUiState(
                autoDescription = "A white pickup truck with a dented front bumper.",
                saveStatus = SaveStatus.SavedToDrive,
            ),
            photo = null,
            onTakePicture = {},
            onPickDriveFolder = {},
            onVerdict = {},
        )
    }
}
