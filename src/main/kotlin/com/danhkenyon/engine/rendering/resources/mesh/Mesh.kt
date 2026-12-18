package com.danhkenyon.engine.rendering.resources.mesh

import com.danhkenyon.engine.rendering.RenderCommandExecutor
import com.danhkenyon.engine.rendering.resources.GPUResource

interface Mesh : GPUResource {
    val vertexCount: Int
    val indexCount: Int
    val isIndexed: Boolean

    fun render(executor: RenderCommandExecutor)
}