package com.lmorda.ondeviceai.domain

fun Throwable.errorMessage(): String = message ?: javaClass.simpleName
