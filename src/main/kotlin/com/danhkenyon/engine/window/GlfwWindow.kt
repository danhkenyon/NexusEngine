package com.danhkenyon.engine.window

import org.lwjgl.glfw.GLFW.*

abstract class GlfwWindow(config: WindowConfig) : Window(config) {
    private var windowHandle = 0L
    private var glfwInitialized = false
    private var framebufferWidthValue = config.width
    private var framebufferHeightValue = config.height

    final override val handle: Long
        get() = windowHandle
    final override val framebufferWidth: Int
        get() = framebufferWidthValue
    final override val framebufferHeight: Int
        get() = framebufferHeightValue
    final override val isCreated: Boolean
        get() = windowHandle != 0L

    protected abstract fun configureHints()

    protected open fun afterCreate() {}
    protected open fun beforeDestroy() {}

    final override fun create() {
        check(!isCreated) { "Window has already been created" }

        try {
            if (!glfwInit()) throw IllegalStateException("[Error] Failed to initialise GLFW")
            glfwInitialized = true

            glfwDefaultWindowHints()
            configureHints()

            val monitor = if (config.fullscreen) glfwGetPrimaryMonitor() else 0L
            windowHandle = glfwCreateWindow(
                config.width,
                config.height,
                config.title,
                monitor,
                0L
            )

            if (windowHandle == 0L) {
                throw IllegalStateException("[Error] Failed to create GLFW window")
            }

            glfwSetFramebufferSizeCallback(windowHandle) { _, width, height ->
                framebufferWidthValue = width
                framebufferHeightValue = height
            }

            afterCreate()

            if (config.visible) glfwShowWindow(windowHandle)
        } catch (exception: Throwable) {
            destroy()
            throw exception
        }
    }

    final override fun pollEvents() {
        glfwPollEvents()
    }
    final override fun shouldClose(): Boolean {
        return !isCreated || glfwWindowShouldClose(windowHandle)
    }
    final override fun requestClose() {
        if (isCreated) glfwSetWindowShouldClose(windowHandle, true)

    }

    final override fun setTitle(title: String) {
        if (isCreated) glfwSetWindowTitle(windowHandle, title)
    }

    final override fun destroy() {
        try {
            if (isCreated) {
                try {
                    beforeDestroy()
                } finally {
                    glfwDestroyWindow(windowHandle)
                    windowHandle = 0L
                }
            }
        } finally {
            if (glfwInitialized) {
                glfwTerminate()
                glfwInitialized = false
            }
        }
    }
}