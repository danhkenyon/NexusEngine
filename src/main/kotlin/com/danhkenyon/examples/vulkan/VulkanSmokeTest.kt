package com.danhkenyon.examples.vulkan

import com.danhkenyon.engine.Engine
import com.danhkenyon.engine.EngineConfig
import com.danhkenyon.engine.RenderAPI
import com.danhkenyon.engine.rendering.RenderSettings
import com.danhkenyon.engine.window.WindowConfig

/**
 * Minimal real-driver smoke test for the Vulkan instance/surface/swapchain path.
 * A running window with a dark blue clear colour indicates successful presentation.
 */
fun main() {
    Engine(EngineConfig(
        renderAPI = RenderAPI.VULKAN,
        window = WindowConfig(
            title = "Nexus Engine | Vulkan presentation smoke test",
            width = 1024,
            height = 640,
            vsync = true
        ),
        renderSettings = RenderSettings(
            clearRed = 0.025f,
            clearGreen = 0.055f,
            clearBlue = 0.12f
        )
    )).run()
}
