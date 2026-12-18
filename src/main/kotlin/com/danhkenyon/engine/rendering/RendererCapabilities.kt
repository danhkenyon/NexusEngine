package com.danhkenyon.engine.rendering

import com.danhkenyon.engine.RenderAPI

data class RendererCapabilities(
    val api: RenderAPI,
    val apiVersion: String,
    val vendor: String,
    val renderer: String,
    val supportsVSync: Boolean,
    val supportsComputeShaders: Boolean,
    val supportsInstancing: Boolean,
    val supportsGeometryShaders: Boolean,
    val maxTextureSize: Int
)