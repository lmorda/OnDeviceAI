package com.lmorda.ondeviceai.data

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.DocumentsContract
import androidx.core.content.edit
import androidx.core.net.toUri
import com.lmorda.ondeviceai.domain.Capture
import com.lmorda.ondeviceai.domain.CaptureExporter
import com.lmorda.ondeviceai.domain.Verdict
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.FileNotFoundException
import java.text.DateFormat
import java.util.Date
import javax.inject.Inject

private const val KEY_TREE_URI = "tree_uri"
private const val NOT_DESCRIBED_TEXT = "Could not be described"
private const val COLOR_PASSED = "2E7D32"
private const val COLOR_FAILED = "C62828"
private const val COLOR_NOT_REVIEWED = "757575"
private const val DOCUMENT_TITLE = "On-Device AI Photo Descriptions"
private const val FILE_NAME = "On-Device AI Photo Log.docx"
private const val MIME_DOCX = "application/vnd.openxmlformats-officedocument.wordprocessingml.document"

class DriveDocxExporter @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val docxBuilder: DocxBuilder,
) : CaptureExporter {

    private val dateFormat = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
    private val prefs = context.getSharedPreferences("export", Context.MODE_PRIVATE)

    override suspend fun hasDestination(): Boolean = withContext(Dispatchers.IO) {
        prefs.getString(KEY_TREE_URI, null) != null
    }

    override suspend fun setDestination(treeUri: String) = withContext(Dispatchers.IO) {
        context.contentResolver.takePersistableUriPermission(
            treeUri.toUri(),
            Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
        )
        prefs.edit { putString(KEY_TREE_URI, treeUri) }
    }

    override suspend fun export(captures: List<Capture>) = withContext(Dispatchers.IO) {
        val treeUri = prefs.getString(KEY_TREE_URI, null)?.toUri() ?: error("No Drive folder selected")
        val entries = captures.map { it.toDocxEntry() }
        val folder = DocumentsContract.buildDocumentUriUsingTree(treeUri, DocumentsContract.getTreeDocumentId(treeUri))
        val document = findLogDocument(folder)
            ?: DocumentsContract.createDocument(context.contentResolver, folder, MIME_DOCX, FILE_NAME)
            ?: error("Could not create $FILE_NAME")
        val output = try {
            context.contentResolver.openOutputStream(document, "wt")
        } catch (_: FileNotFoundException) {
            context.contentResolver.openOutputStream(document, "w")
        }
        output?.use { docxBuilder.write(title = DOCUMENT_TITLE, entries = entries, output = it) }
            ?: error("Could not open $FILE_NAME for writing")
    }

    private fun Capture.toDocxEntry(): DocxEntry {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(photo.path, bounds)
        return DocxEntry(
            heading = dateFormat.format(Date(timestampMillis)),
            photo = photo,
            photoWidth = bounds.outWidth,
            photoHeight = bounds.outHeight,
            text = description ?: NOT_DESCRIBED_TEXT,
            error = errorMessage,
            result = when {
                verdict == Verdict.Passed -> "Result: Passed"
                verdict == Verdict.Failed -> "Result: Failed"
                description != null -> "Result: Not reviewed"
                else -> null
            },
            resultColorHex = when (verdict) {
                Verdict.Passed -> COLOR_PASSED
                Verdict.Failed -> COLOR_FAILED
                null -> COLOR_NOT_REVIEWED
            },
        )
    }

    private fun findLogDocument(folder: Uri): Uri? {
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(
            folder,
            DocumentsContract.getDocumentId(folder),
        )
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
        )
        context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
            while (cursor.moveToNext()) {
                if (cursor.getString(1) == FILE_NAME) {
                    return DocumentsContract.buildDocumentUriUsingTree(folder, cursor.getString(0))
                }
            }
        }
        return null
    }
}
