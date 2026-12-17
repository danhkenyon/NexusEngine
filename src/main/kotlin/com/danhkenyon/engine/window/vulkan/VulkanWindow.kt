package com.danhkenyon.engine.window.vulkan

import com.danhkenyon.engine.window.*

import org.lwjgl.glfw.GLFW.*
import org.lwjgl.glfw.GLFWVulkan.*
import org.lwjgl.system.MemoryStack
import org.lwjgl.vulkan.VkInstance

class VulkanWindow(config: WindowConfig) : GlfwWindow(config) {
    override fun configureHints() {
        glfwWindowHint(GLFW_CLIENT_API, GLFW_NO_API)
        glfwWindowHint(GLFW_RESIZABLE, if (config.resizable) GLFW_TRUE else GLFW_FALSE)
    }
    override fun afterCreate() {
        if (!glfwVulkanSupported()) {
            throw IllegalStateException("Vulkan is not supported on this system")
        }
    }

    override fun present() {

    }

    fun createSurface(instance: VkInstance): Long {
        check(isCreated) { "Window must be created before creating a Vulkan surface" }

        MemoryStack.stackPush().use { stack ->
            val surfacePointer = stack.mallocLong(1)
            val result = glfwCreateWindowSurface(
                instance,
                handle,
                null,
                surfacePointer
            )

            check(result == 0) { "Failed to create Vulkan surface: $result" }

            return surfacePointer[0]
        }
    }
}