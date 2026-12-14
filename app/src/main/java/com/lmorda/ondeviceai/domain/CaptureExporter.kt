package com.lmorda.ondeviceai.domain

interface CaptureExporter {
    suspend fun hasDestination(): Boolean
    suspend fun setDestination(treeUri: String)
    suspend fun export(captures: List<Capture>)
}
