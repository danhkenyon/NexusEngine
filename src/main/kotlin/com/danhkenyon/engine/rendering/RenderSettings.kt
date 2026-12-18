package com.danhkenyon.engine.rendering

data class RenderSettings(
    val clearRed: Float = 0.08f,
    val clearGreen: Float = 0.08f,
    val clearBlue: Float = 0.12f,
    val clearAlpha: Float = 1.0f,

    val clearColorBuffer: Boolean = true,
    val clearDepthBuffer: Boolean = true,
    val clearStencilBuffer: Boolean = false,

    val depthTest: Boolean = true,
    val depthWrite: Boolean = true,
    val depthFunction: DepthFunction = DepthFunction.LESS,

    val stencilTest: Boolean = false
) {
    init {
        require(clearRed in 0f..1f)
        require(clearGreen in 0f..1f)
        require(clearBlue in 0f..1f)
        require(clearAlpha in 0f..1f)
    }
}