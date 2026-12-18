package com.danhkenyon.engine.rendering.opengl

data class OpenGLCapabilities(
    val majorVersion: Int,
    val minorVersion: Int,
    val supportsDebugOutput: Boolean,
    val supportsComputeShaders: Boolean,
    val supportsInstancing: Boolean,
    val supportsGeometryShaders: Boolean,
    val supportsTessellationShaders: Boolean,
    val supportsDirectStateAccess: Boolean
)