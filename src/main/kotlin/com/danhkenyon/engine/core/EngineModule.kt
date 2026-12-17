package com.danhkenyon.engine.core

interface EngineModule {
    fun onInitialize(context: EngineContext) {}

    fun onBeginFrame(context: EngineContext) {}

    fun onFixedUpdate(context: EngineContext, fixedDeltaTime: Double) {}
    fun onUpdate(context: EngineContext, deltaTime: Double) {}

    fun onRender(context: EngineContext) {}
    fun onShutdown(context: EngineContext) {}
}