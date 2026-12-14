package com.lmorda.ondeviceai.data

import android.content.Context
import androidx.core.net.toUri
import com.lmorda.ondeviceai.domain.PhotoReader
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

class ContentPhotoReader @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : PhotoReader {

    override suspend fun read(photoUri: String): ByteArray = withContext(Dispatchers.IO) {
        context.contentResolver.openInputStream(photoUri.toUri())?.use { it.readBytes() }
            ?: error("Could not open $photoUri")
    }
}
