package com.danhkenyon.engine.rendering.factories

import com.danhkenyon.engine.RenderAPI
import com.danhkenyon.engine.rendering.opengl.resources.OpenGLTexture
import com.danhkenyon.engine.rendering.resources.texture.*

object TextureFactory {

    fun create(
        renderAPI: RenderAPI,
        data: TextureData,
        config: TextureConfig = TextureConfig()
    ): Texture {
        return when (renderAPI) {
            RenderAPI.OPENGL -> OpenGLTexture(data, config)
            RenderAPI.VULKAN -> throw UnsupportedOperationException(
                "Vulkan texture creation is not implemented yet."
            )
        }
    }
}