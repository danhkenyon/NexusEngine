package com.danhkenyon.engine.rendering.factories

import com.danhkenyon.engine.RenderAPI
import com.danhkenyon.engine.rendering.Renderer
import com.danhkenyon.engine.rendering.opengl.OpenGLRenderer
import com.danhkenyon.engine.rendering.vulkan.VulkanRenderer

object RendererFactory {

    fun create(api: RenderAPI): Renderer {
        return when (api) {
            RenderAPI.OPENGL -> OpenGLRenderer()
            RenderAPI.VULKAN -> VulkanRenderer()
        }
    }
}