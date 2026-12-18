package com.danhkenyon.engine.rendering.vulkan

import com.danhkenyon.engine.RenderAPI
import com.danhkenyon.engine.rendering.RenderContext
import com.danhkenyon.engine.rendering.Renderer
import com.danhkenyon.engine.rendering.RendererCapabilities
import com.danhkenyon.engine.rendering.RendererState

class VulkanRenderer : Renderer {
    override var state: RendererState = RendererState.NEW
        private set
    override var capabilities: RendererCapabilities? = null
        private set
    private var context: RenderContext? = null

    override fun initialize(context: RenderContext) {
        check(state == RendererState.NEW) { "Vulkan renderer has already been initialized." }
        require(context.config.renderAPI == RenderAPI.VULKAN) { "VulkanRenderer requires RenderAPI.VULKAN." }
        require(context.window.isCreated) { "The GLFW window must be created before initializing Vulkan." }

        state = RendererState.INITIALIZING

        try {
            this.context = context

            // Vulkan instance, physical device, logical device,
            // surface and swapchain initialization will be implemented
            // in the Vulkan implementation stage.

            throw UnsupportedOperationException("Vulkan rendering has not been implemented yet.")
        } catch (exception: Exception) {
            state = RendererState.FAILED
            this.context = null
            throw exception
        }
    }

    override fun beginFrame() {
        check(state == RendererState.READY) { "Vulkan renderer is not ready." }

        // Acquire swapchain image and begin command recording.
    }

    override fun endFrame() {
        check(state == RendererState.FRAME_STARTED) { "No Vulkan frame is currently active." }

        // Submit command buffer and present swapchain image.
    }

    override fun shutdown() {
        if (state == RendererState.SHUTDOWN || state == RendererState.NEW) {
            state = RendererState.SHUTDOWN
            return
        }

        state = RendererState.SHUTTING_DOWN
        capabilities = null
        context = null

        state = RendererState.SHUTDOWN
    }
}