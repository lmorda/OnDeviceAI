package com.lmorda.ondeviceai.domain.usecase

import android.util.Log
import kotlinx.coroutines.CancellationException

internal const val LOG_TAG = "OnDeviceAI"

internal inline fun <T> runCatchingLogged(message: String, block: () -> T): Result<T> = try {
    Result.success(block())
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    Log.w(LOG_TAG, message, e)
    Result.failure(e)
}
