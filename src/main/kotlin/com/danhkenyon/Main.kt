package com.danhkenyon

import com.danhkenyon.engine.*
import com.danhkenyon.engine.assets.*
import com.danhkenyon.engine.assets.async.*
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

    val asyncAssetManager = AsyncAssetManager(
        renderAPI = RenderAPI.OPENGL,
        assetManager = assetManager
    )

    engine.registerModule(
        AsyncAssetDeduplicationTestModule(
            assetManager = assetManager,
            asyncAssetManager = asyncAssetManager
        )
    )

    engine.run()
}