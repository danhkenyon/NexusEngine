package com.danhkenyon.engine.rendering

interface Renderer {
    val state: RendererState
    val capabilities: RendererCapabilities?

    fun initialize(context: RenderContext)
    fun beginFrame()
    fun endFrame()
    fun shutdown()
}