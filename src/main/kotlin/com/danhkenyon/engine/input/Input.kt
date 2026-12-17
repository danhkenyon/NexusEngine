package com.danhkenyon.engine.input

class Input {
    private val keysDown = mutableSetOf<Key>()
    private val keysPressed = mutableSetOf<Key>()
    private val keysReleased = mutableSetOf<Key>()
    private val buttonsDown = mutableSetOf<MouseButton>()
    private val buttonsPressed = mutableSetOf<MouseButton>()
    private val buttonsReleased = mutableSetOf<MouseButton>()

    var mouseX: Double = 0.0
        private set
    var mouseY: Double = 0.0
        private set
    var mouseDeltaX: Double = 0.0
        private set
    var mouseDeltaY: Double = 0.0
        private set
    var scrollX: Double = 0.0
        private set
    var scrollY: Double = 0.0
        private set

    fun isKeyDown(key: Key): Boolean = key in keysDown
    fun isKeyPressed(key: Key): Boolean = key in keysPressed
    fun isKeyReleased(key: Key): Boolean = key in keysReleased

    fun isMouseButtonDown(button: MouseButton): Boolean = button in buttonsDown
    fun isMouseButtonPressed(button: MouseButton): Boolean = button in buttonsPressed
    fun isMouseButtonReleased(button: MouseButton): Boolean = button in buttonsReleased

    internal fun keyDown(key: Key) {
        if (keysDown.add(key)) {
            keysPressed.add(key)
        }
    }
    internal fun keyUp(key: Key) {
        if (keysDown.remove(key)) {
            keysReleased.add(key)
        }
    }

    internal fun mouseButtonDown(button: MouseButton) {
        if (buttonsDown.add(button)) {
            buttonsPressed.add(button)
        }
    }
    internal fun mouseButtonUp(button: MouseButton) {
        if (buttonsDown.remove(button)) {
            buttonsReleased.add(button)
        }
    }
    internal fun updateMousePosition(x: Double, y: Double) {
        mouseDeltaX += x - mouseX
        mouseDeltaY += y - mouseY

        mouseX = x
        mouseY = y
    }
    internal fun addScroll(x: Double, y: Double) {
        scrollX += x
        scrollY += y
    }

    internal fun beginFrame() {
        keysPressed.clear()
        keysReleased.clear()

        buttonsPressed.clear()
        buttonsReleased.clear()

        mouseDeltaX = 0.0
        mouseDeltaY = 0.0

        scrollX = 0.0
        scrollY = 0.0
    }
    internal fun releaseAll() {
        keysReleased.addAll(keysDown)
        buttonsReleased.addAll(buttonsDown)

        keysDown.clear()
        buttonsDown.clear()
    }
}