package com.lmorda.ondeviceai.fakes

import com.lmorda.ondeviceai.domain.PhotoReader

class FakePhotoReader(private val bytes: ByteArray = byteArrayOf(1, 2, 3)) : PhotoReader {
    override suspend fun read(photoUri: String): ByteArray = bytes
}
