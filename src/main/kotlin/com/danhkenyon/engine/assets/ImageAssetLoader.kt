package com.danhkenyon.engine.assets

import com.danhkenyon.engine.RenderAPI
import com.danhkenyon.engine.rendering.factories.*
import com.danhkenyon.engine.rendering.resources.texture.*
import org.lwjgl.stb.STBImage
import org.lwjgl.system.MemoryStack
import org.lwjgl.system.MemoryUtil

object ImageAssetLoader {

    fun loadTexture(
        renderAPI: RenderAPI,
        path: AssetPath,
        config: TextureConfig = TextureConfig()
    ): Texture {
        val encodedBytes = AssetIO.readBytes(path)
        val encodedBuffer = MemoryUtil.memAlloc(encodedBytes.size)

        try {
            encodedBuffer.put(encodedBytes)
            encodedBuffer.flip()

            return MemoryStack.stackPush().use { stack ->
                val widthBuffer = stack.mallocInt(1)
                val heightBuffer = stack.mallocInt(1)
                val channelsBuffer = stack.mallocInt(1)

                val pixels = STBImage.stbi_load_from_memory(
                    encodedBuffer,
                    widthBuffer,
                    heightBuffer,
                    channelsBuffer,
                    4
                ) ?: throw AssetLoadException(
                    "Failed to decode image '${path.path}': " +
                            (STBImage.stbi_failure_reason() ?: "Unknown STB error")
                )

                try {
                    val textureData = TextureData(
                        width = widthBuffer.get(0),
                        height = heightBuffer.get(0),
                        pixels = pixels
                    )

                    TextureFactory.create(renderAPI, textureData, config)
                } catch (exception: Exception) {
                    throw AssetLoadException(
                        "Failed to create texture from '${path.path}'",
                        exception
                    )
                } finally {
                    STBImage.stbi_image_free(pixels)
                }
            }
        } finally {
            MemoryUtil.memFree(encodedBuffer)
        }
    }
}
