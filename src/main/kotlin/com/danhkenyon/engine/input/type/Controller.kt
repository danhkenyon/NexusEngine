package com.danhkenyon.engine.input.type

import org.lwjgl.glfw.GLFW.*

object Controller {
    fun isConnected(id: Int): Boolean = glfwJoystickPresent(id)
    fun getConnectedControllers(): List<Int> = (GLFW_JOYSTICK_1..GLFW_JOYSTICK_LAST).filter { isConnected(it) }

    fun getState(id: Int): ControllerState? {
        if (!isConnected(id)) return null

        val name = glfwGetJoystickName(id) ?: "Unknown Controller"

        val axesBuffer = glfwGetJoystickAxes(id)
        val buttonsBuffer = glfwGetJoystickButtons(id)

        val axes = if (axesBuffer != null) List(axesBuffer.remaining()) { axesBuffer.get(it) }
                else emptyList()
        val buttons = if (buttonsBuffer != null) List(buttonsBuffer.remaining()) { buttonsBuffer.get(it).toInt() == GLFW_PRESS }
                else emptyList()

        return ControllerState(
            id = id,
            name = name,
            axes = axes,
            buttons = buttons
        )
    }
}