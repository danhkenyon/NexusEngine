package com.danhkenyon.engine.input

import org.lwjgl.glfw.GLFW.*

enum class MouseButton(val glfwCode: Int) {

    LEFT(GLFW_MOUSE_BUTTON_LEFT),
    RIGHT(GLFW_MOUSE_BUTTON_RIGHT),
    MIDDLE(GLFW_MOUSE_BUTTON_MIDDLE),

    BUTTON_4(GLFW_MOUSE_BUTTON_4),
    BUTTON_5(GLFW_MOUSE_BUTTON_5),
    BUTTON_6(GLFW_MOUSE_BUTTON_6),
    BUTTON_7(GLFW_MOUSE_BUTTON_7),
    BUTTON_8(GLFW_MOUSE_BUTTON_8);

    companion object {
        private val lookup = entries.associateBy { it.glfwCode }

        fun fromGLFW(code: Int): MouseButton? {
            return lookup[code]
        }
    }
}