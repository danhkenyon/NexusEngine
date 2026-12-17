package com.danhkenyon.engine.input

import com.danhkenyon.engine.core.*
import com.danhkenyon.engine.event.events.input.*
import com.danhkenyon.engine.event.events.window.WindowFocusChangedEvent

import org.lwjgl.glfw.*
import org.lwjgl.glfw.GLFW.*

class InputModule : EngineModule {
    private var context: EngineContext? = null

    private var keyCallback: GLFWKeyCallback? = null
    private var charCallback: GLFWCharCallback? = null
    private var cursorCallback: GLFWCursorPosCallback? = null
    private var mouseCallback: GLFWMouseButtonCallback? = null
    private var scrollCallback: GLFWScrollCallback? = null
    private var focusCallback: GLFWWindowFocusCallback? = null

    override fun onInitialize(context: EngineContext) {
        this.context = context

        val window = context.window.handle
        val input = context.input
        val events = context.eventBus

        keyCallback = GLFWKeyCallback.create { _, key, _, action, modifiers ->
            val keyCode = Key.fromGLFW(key)

            when (action) {
                GLFW_PRESS -> {
                    input.keyDown(keyCode)
                    events.post(
                        KeyPressedEvent(
                            keyCode,
                            modifiers,
                            false
                        )
                    )
                }
                GLFW_REPEAT -> {
                    events.post(
                        KeyPressedEvent(
                            keyCode,
                            modifiers,
                            true
                        )
                    )
                }
                GLFW_RELEASE -> {
                    input.keyUp(keyCode)
                    events.post(
                        KeyReleasedEvent(
                            keyCode,
                            modifiers
                        )
                    )
                }
            }
        }.also { glfwSetKeyCallback(window, it) }
        charCallback = GLFWCharCallback.create { _, codepoint ->
            if (Character.isValidCodePoint(codepoint)) {
                val chars = Character.toChars(codepoint)
                for (character in chars) events.post(CharacterTypedEvent(character))
            }
        }.also { glfwSetCharCallback(window, it) }
        cursorCallback = GLFWCursorPosCallback.create { _, x, y ->
            val oldX = input.mouseX
            val oldY = input.mouseY

            input.updateMousePosition(x, y)
            events.post(
                MouseMovedEvent(
                    x, y,
                    x - oldX, y - oldY
                )
            )
        }.also { glfwSetCursorPosCallback(window, it) }
        mouseCallback = GLFWMouseButtonCallback.create { _, button, action, modifiers ->
            val mouseButton = MouseButton.fromGLFW(button) ?: return@create

            when (action) {
                GLFW_PRESS -> {
                    input.mouseButtonDown(mouseButton)
                    events.post(
                        MouseButtonPressedEvent(
                            mouseButton,
                            modifiers
                        )
                    )
                }
                GLFW_RELEASE -> {
                    input.mouseButtonUp(mouseButton)
                    events.post(
                        MouseButtonReleasedEvent(
                            mouseButton,
                            modifiers
                        )
                    )
                }
            }
        }.also { glfwSetMouseButtonCallback(window, it) }
        scrollCallback = GLFWScrollCallback.create { _, x, y ->
            input.addScroll(x, y)
            events.post(MouseScrolledEvent(x, y))
        }.also { glfwSetScrollCallback(window, it) }
        focusCallback = GLFWWindowFocusCallback.create { _, focused ->
            if (!focused) input.releaseAll()
            events.post(WindowFocusChangedEvent(focused))
        }.also { glfwSetWindowFocusCallback(window, it) }

        context.logger.info("Input system initialised")
    }

    override fun onBeginFrame(context: EngineContext) {
        context.input.beginFrame()
    }

    override fun onShutdown(context: EngineContext) {
        val window = context.window.handle

        if (window != 0L) {
            glfwSetKeyCallback(window, null)
            glfwSetCharCallback(window, null)
            glfwSetCursorPosCallback(window, null)
            glfwSetMouseButtonCallback(window, null)
            glfwSetScrollCallback(window, null)
            glfwSetWindowFocusCallback(window, null)
        }

        keyCallback?.free()
        charCallback?.free()
        cursorCallback?.free()
        mouseCallback?.free()
        scrollCallback?.free()
        focusCallback?.free()

        keyCallback = null
        charCallback = null
        cursorCallback = null
        mouseCallback = null
        scrollCallback = null
        focusCallback = null

        context.input.releaseAll()

        context.logger.info("Input system shut down")
    }
}