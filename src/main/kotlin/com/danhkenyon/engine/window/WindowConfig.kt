package com.danhkenyon.engine.window

data class WindowConfig(
    val title: String = "Nexus Engine",
    val width: Int = 1280,
    val height: Int = 720,
    val vsync: Boolean = true,
    val fullscreen: Boolean = false,
    val resizable: Boolean = true,
    val visible: Boolean = true
) {
    init {
        require(width > 0) { "Window width must be positive" }
        require(height > 0) { "Window height must be positive" }
    }
}