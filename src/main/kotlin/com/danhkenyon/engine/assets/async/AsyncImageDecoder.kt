package com.danhkenyon.engine.assets.async

import com.danhkenyon.engine.assets.*
import org.lwjgl.stb.STBImage
import org.lwjgl.system.MemoryUtil

object AsyncImageDecoder {

    fun decode(path: AssetPath): DecodedTexture {
        println("[ASYNC ASSETS] Worker started: ${Thread.currentThread().name}")
        println("[ASYNC ASSETS] Reading image: ${path.path}")

        val encodedBytes = AssetIO.readBytes(path)

        println("[ASYNC ASSETS] Read ${encodedBytes.size} encoded bytes")

        require(encodedBytes.isNotEmpty()) {
            "Image file is empty: ${path.path}"
        }

        val encodedBuffer = MemoryUtil.memAlloc(encodedBytes.size)

        try {
            encodedBuffer.put(encodedBytes)
            encodedBuffer.flip()

            println("[ASYNC ASSETS] Starting STB image decoding")

            val widthBuffer = MemoryUtil.memAllocInt(1)
            val heightBuffer = MemoryUtil.memAllocInt(1)
            val channelsBuffer = MemoryUtil.memAllocInt(1)

            try {
                val pixels = STBImage.stbi_load_from_memory(
                    encodedBuffer,
                    widthBuffer,
                    heightBuffer,
                    channelsBuffer,
                    4
                ) ?: throw AssetLoadException(
                    "Failed to decode image '${path.path}': ${STBImage.stbi_failure_reason()}"
                )

                try {
                    val width = widthBuffer.get(0)
                    val height = heightBuffer.get(0)

                    println("[ASYNC ASSETS] STB decoded image: ${width}x${height}")

                    val byteCount = width.toLong() * height.toLong() * 4L

                    require(
                        width > 0 &&
                                height > 0 &&
                                byteCount <= Int.MAX_VALUE
                    ) {
                        "Invalid image dimensions: ${width}x${height}"
                    }

                    val output = MemoryUtil.memAlloc(byteCount.toInt())
                    var ownershipTransferred = false

                    try {
                        output.put(pixels.duplicate())
                        output.flip()

                        val decoded = DecodedTexture(width, height, output)
                        ownershipTransferred = true

                        println("[ASYNC ASSETS] Image decoding completed")

                        return decoded
                    } finally {
                        if (!ownershipTransferred) {
                            MemoryUtil.memFree(output)
                        }
                    }
                } finally {
                    STBImage.stbi_image_free(pixels)
                }
            } finally {
                MemoryUtil.memFree(widthBuffer)
                MemoryUtil.memFree(heightBuffer)
                MemoryUtil.memFree(channelsBuffer)
            }
        } finally {
            MemoryUtil.memFree(encodedBuffer)
        }
    }

    fun release(texture: DecodedTexture) {
        MemoryUtil.memFree(texture.pixels)
    }
}