package com.danhkenyon.engine.assets.async

import com.danhkenyon.engine.core.*

class AsyncAssetModule(
    val assetManager: AsyncAssetManager
) : EngineModule {
    override fun onInitialize(context: EngineContext) {
        assetManager.bindRenderThread()
    }
    override fun onBeginFrame(context: EngineContext) {
        assetManager.processUploads()
    }
    override fun onShutdown(context: EngineContext) {
        assetManager.close()
    }
}