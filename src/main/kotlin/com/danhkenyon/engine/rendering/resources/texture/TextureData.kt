package com.danhkenyon.engine.rendering.resources.texture

import java.nio.ByteBuffer

data class TextureData(
    val width: Int,
    val height: Int,
    val pixels: ByteBuffer
) {
    init {
        require(width > 0) { "Texture width must be positive." }
        require(height > 0) { "Texture height must be positive." }

        val expectedSize = width.toLong() * height.toLong() * 4L

        require(expectedSize <= Int.MAX_VALUE) { "Texture is too large." }
        require(pixels.remaining() >= expectedSize.toInt()) { "Insufficient pixel data. Expected $expectedSize bytes." }
    }
}