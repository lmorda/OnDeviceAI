package com.lmorda.ondeviceai.domain

interface ImageDescriptionGenerator {
    suspend fun warmUp()
    suspend fun describe(imageBytes: ByteArray): Result<String>
    fun close()
}
