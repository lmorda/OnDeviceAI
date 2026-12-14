package com.lmorda.ondeviceai.domain

import java.io.File

data class Capture(
    val timestampMillis: Long,
    val photo: File,
    val description: String?,
    val errorMessage: String? = null,
    val verdict: Verdict? = null,
)
