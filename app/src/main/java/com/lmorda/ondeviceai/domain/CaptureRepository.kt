package com.lmorda.ondeviceai.domain

interface CaptureRepository {
    suspend fun save(imageBytes: ByteArray, description: String?, errorMessage: String?): Capture
    suspend fun setVerdict(timestampMillis: Long, verdict: Verdict)
    suspend fun all(): List<Capture>
}
