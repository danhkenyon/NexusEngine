package com.danhkenyon.engine

import com.danhkenyon.engine.window.WindowConfig

data class EngineConfig(
    val renderAPI: RenderAPI = RenderAPI.OPENGL,
    val window: WindowConfig = WindowConfig(),

    val targetUPS: Int = 60,
    val maxFrameDelta: Double = 0.25,
    val maxFPS: Int? = null
) {
    init {
        require(targetUPS > 0) {
            "Target UPS must be positive"
        }
        require(maxFrameDelta > 0.0) {
            "Maximum frame delta must be positive"
        }
        require(maxFPS == null || maxFPS > 0) {
            "Maximum FPS must be positive"
        }
    }
}