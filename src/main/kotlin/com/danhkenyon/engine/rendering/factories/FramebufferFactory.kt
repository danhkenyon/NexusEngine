package com.danhkenyon.engine.rendering.factories

import com.danhkenyon.engine.RenderAPI
import com.danhkenyon.engine.rendering.opengl.resources.OpenGLFramebuffer
import com.danhkenyon.engine.rendering.resources.Framebuffer

object FramebufferFactory {
    fun create(renderAPI: RenderAPI, width: Int, height: Int): Framebuffer =
        when (renderAPI) {
            RenderAPI.OPENGL -> OpenGLFramebuffer(width, height)
            RenderAPI.VULKAN -> throw UnsupportedOperationException(
                "Vulkan framebuffer creation is not implemented yet."
            )
        }
}
