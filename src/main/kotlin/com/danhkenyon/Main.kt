package com.danhkenyon

import com.danhkenyon.engine.Engine
import com.danhkenyon.engine.EngineConfig
import com.danhkenyon.engine.RenderAPI
import com.danhkenyon.engine.window.WindowConfig

/**
 * Minimal desktop entry point. Replace or extend this configuration when
 * embedding NexusEngine into an application.
 */
fun main() {
    Engine(
        EngineConfig(
            renderAPI = RenderAPI.OPENGL,
            window = WindowConfig(
                title = "Nexus Engine",
                width = 1280,
                height = 720
            )
        )
    ).run()
}
