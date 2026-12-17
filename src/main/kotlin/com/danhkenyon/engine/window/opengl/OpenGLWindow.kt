package com.danhkenyon.engine.window.opengl

import com.danhkenyon.engine.window.*

import org.lwjgl.glfw.GLFW.*
import org.lwjgl.opengl.GL
import org.lwjgl.opengl.GL11.*

class OpenGLWindow(
    config: WindowConfig
) : GlfwWindow(config) {
    override fun configureHints() {
        glfwWindowHint(GLFW_CLIENT_API, GLFW_OPENGL_API)
        glfwWindowHint(GLFW_CONTEXT_VERSION_MAJOR, 3)
        glfwWindowHint(GLFW_CONTEXT_VERSION_MINOR, 3)
        glfwWindowHint(GLFW_OPENGL_PROFILE, GLFW_OPENGL_CORE_PROFILE)
        glfwWindowHint(GLFW_RESIZABLE, if (config.resizable) GLFW_TRUE else GLFW_FALSE)
    }

    override fun afterCreate() {
        glfwMakeContextCurrent(handle)

        GL.createCapabilities()

        glfwSwapInterval(if (config.vsync) 1 else 0)
        glViewport(
            0, 0,
            framebufferWidth,
            framebufferHeight
        )
    }

    override fun present() {
        glfwSwapBuffers(handle)
    }

    override fun beforeDestroy() {
        glfwMakeContextCurrent(0L)
        GL.setCapabilities(null)
    }
}