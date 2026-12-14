package com.lmorda.ondeviceai.fakes

import com.lmorda.ondeviceai.domain.Capture
import com.lmorda.ondeviceai.domain.CaptureRepository
import com.lmorda.ondeviceai.domain.Verdict
import java.io.File

class FakeCaptureRepository : CaptureRepository {
    val captures = mutableListOf<Capture>()
    var nextId = 1L

    override suspend fun save(imageBytes: ByteArray, description: String?, errorMessage: String?): Capture =
        Capture(
            timestampMillis = nextId++,
            photo = File("photo.jpg"),
            description = description,
            errorMessage = errorMessage,
        )
            .also { captures += it }

    override suspend fun setVerdict(timestampMillis: Long, verdict: Verdict) {
        val index = captures.indexOfFirst { it.timestampMillis == timestampMillis }
        captures[index] = captures[index].copy(verdict = verdict)
    }

    override suspend fun all(): List<Capture> = captures.toList()
}
