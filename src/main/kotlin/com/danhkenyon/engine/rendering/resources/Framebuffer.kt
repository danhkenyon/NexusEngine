package com.danhkenyon.engine.rendering.resources

import com.danhkenyon.engine.rendering.resources.texture.Texture

/** Off-screen colour target with a depth attachment. Implementations are backend-specific. */
interface Framebuffer : GPUResource {
    val width: Int
    val height: Int
    val colorTexture: Texture
    fun bind()
    fun unbind()
    fun resize(width: Int, height: Int)
}
