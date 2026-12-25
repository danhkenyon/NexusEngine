package com.danhkenyon.engine.rendering.vulkan

import com.danhkenyon.engine.RenderAPI
import com.danhkenyon.engine.rendering.RendererState
import com.danhkenyon.engine.rendering.factories.RendererFactory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import org.lwjgl.vulkan.KHRSurface.*

class VulkanRendererTest {
    @Test
    fun rendererFactorySelectsVulkanBackendWithoutRequiringGpu() {
        val renderer = RendererFactory.create(RenderAPI.VULKAN)
        assertIs<VulkanRenderer>(renderer)
        assertEquals(RendererState.NEW, renderer.state)
    }

    @Test
    fun compositeAlphaPrefersOpaqueWhenSupported() {
        assertEquals(
            VK_COMPOSITE_ALPHA_OPAQUE_BIT_KHR,
            VulkanRenderer.chooseCompositeAlpha(
                VK_COMPOSITE_ALPHA_OPAQUE_BIT_KHR or VK_COMPOSITE_ALPHA_PRE_MULTIPLIED_BIT_KHR
            )
        )
    }

    @Test
    fun compositeAlphaFallsBackToSupportedMode() {
        assertEquals(
            VK_COMPOSITE_ALPHA_POST_MULTIPLIED_BIT_KHR,
            VulkanRenderer.chooseCompositeAlpha(
                VK_COMPOSITE_ALPHA_POST_MULTIPLIED_BIT_KHR or VK_COMPOSITE_ALPHA_INHERIT_BIT_KHR
            )
        )
    }

    @Test
    fun compositeAlphaRejectsUnsupportedSurfaceCapabilities() {
        assertFailsWith<IllegalStateException> {
            VulkanRenderer.chooseCompositeAlpha(0)
        }
    }

    @Test
    fun uninitialisedRendererCanBeShutDownSafely() {
        val renderer = VulkanRenderer()
        renderer.shutdown()
        assertEquals(RendererState.SHUTDOWN, renderer.state)
        assertEquals(null, renderer.capabilities)
    }
}
