package com.lmorda.ondeviceai.fakes

import com.lmorda.ondeviceai.domain.ImageDescriptionGenerator

class FakeImageDescriptionGenerator(
    var result: Result<String> = Result.success("A white pickup truck"),
) : ImageDescriptionGenerator {
    var closed = false

    override suspend fun warmUp() = Unit

    override suspend fun describe(imageBytes: ByteArray): Result<String> = result

    override fun close() {
        closed = true
    }
}
