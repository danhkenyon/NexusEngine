package com.danhkenyon.engine.window

import com.danhkenyon.engine.RenderAPI
import com.danhkenyon.engine.window.opengl.OpenGLWindow
import com.danhkenyon.engine.window.vulkan.VulkanWindow

object WindowManager {

    fun create(
        api: RenderAPI,
        config: WindowConfig
    ): Window {
        return when (api) {
            RenderAPI.OPENGL -> OpenGLWindow(config)
            RenderAPI.VULKAN -> VulkanWindow(config)
        }
    }
}