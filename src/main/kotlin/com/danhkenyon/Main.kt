package com.danhkenyon

import com.danhkenyon.engine.*
import com.danhkenyon.engine.testing.*
import com.danhkenyon.engine.window.*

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

    engine.registerModule(AssetLoadingTestModule())
    engine.run()
}
