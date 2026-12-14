package com.lmorda.ondeviceai.fakes

import com.lmorda.ondeviceai.domain.Capture
import com.lmorda.ondeviceai.domain.CaptureExporter
import kotlinx.coroutines.CompletableDeferred

class FakeCaptureExporter(var destination: String? = null) : CaptureExporter {
    val exports = mutableListOf<List<Capture>>()
    var exportError: Exception? = null
    var exportGate: CompletableDeferred<Unit>? = null

    override suspend fun hasDestination(): Boolean = destination != null

    override suspend fun setDestination(treeUri: String) {
        destination = treeUri
    }

    override suspend fun export(captures: List<Capture>) {
        exportGate?.await()
        exportError?.let { throw it }
        exports += captures
    }
}
