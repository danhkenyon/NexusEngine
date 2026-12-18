package com.danhkenyon.engine.rendering.resources.texture

import com.danhkenyon.engine.rendering.resources.GPUResource

interface Texture : GPUResource {
    val width: Int
    val height: Int

    fun bind(unit: Int = 0)
    fun unbind(unit: Int = 0)
}