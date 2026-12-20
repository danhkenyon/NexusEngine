package com.danhkenyon.engine.assets.async

import java.nio.ByteBuffer

data class DecodedTexture(
    val width: Int,
    val height: Int,
    val pixels: ByteBuffer
) {
    init {
        require(width > 0)
        require(height > 0)

        val expectedSize = width.toLong() * height.toLong() * 4L

        require(expectedSize <= Int.MAX_VALUE)
        require(pixels.remaining() >= expectedSize.toInt())
        require(pixels.isDirect) { "Decoded texture pixels must use a direct ByteBuffer" }
    }
}