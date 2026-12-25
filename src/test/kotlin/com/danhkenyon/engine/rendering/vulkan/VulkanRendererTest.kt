package com.danhkenyon.engine.rendering.vulkan

import com.danhkenyon.engine.RenderAPI
import com.danhkenyon.engine.rendering.RendererState
import com.danhkenyon.engine.rendering.factories.RendererFactory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class VulkanRendererTest {
    @Test
    fun rendererFactorySelectsVulkanBackendWithoutRequiringGpu() {
        val renderer = RendererFactory.create(RenderAPI.VULKAN)
        assertIs<VulkanRenderer>(renderer)
        assertEquals(RendererState.NEW, renderer.state)
    }

    @Test
    fun uninitialisedRendererCanBeShutDownSafely() {
        val renderer = VulkanRenderer()
        renderer.shutdown()
        assertEquals(RendererState.SHUTDOWN, renderer.state)
        assertEquals(null, renderer.capabilities)
    }
}
