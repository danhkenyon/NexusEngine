package com.danhkenyon

import com.danhkenyon.engine.*
import com.danhkenyon.engine.assets.*
import com.danhkenyon.engine.testing.*
import com.danhkenyon.engine.window.WindowConfig

fun main() {
    val engine = Engine(
        EngineConfig(
            renderAPI = RenderAPI.OPENGL,
            window = WindowConfig(
                title = "Nexus Engine",
                width = 1280,
                height = 720
            )
        )
    )

    val assetManager = AssetManager(RenderAPI.OPENGL)
    engine.registerModule(AssetManagerLifecycleTestModule(assetManager))

    engine.run()
}