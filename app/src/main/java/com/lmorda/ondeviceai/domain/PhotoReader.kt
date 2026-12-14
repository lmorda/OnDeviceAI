package com.lmorda.ondeviceai.domain

interface PhotoReader {
    suspend fun read(photoUri: String): ByteArray
}
