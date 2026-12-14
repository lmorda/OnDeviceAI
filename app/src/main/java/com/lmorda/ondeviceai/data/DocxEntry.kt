package com.lmorda.ondeviceai.data

import java.io.File

data class DocxEntry(
    val heading: String,
    val photo: File,
    val photoWidth: Int,
    val photoHeight: Int,
    val text: String,
    val error: String? = null,
    val result: String? = null,
    val resultColorHex: String? = null,
)
