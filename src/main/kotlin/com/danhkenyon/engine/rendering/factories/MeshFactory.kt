package com.danhkenyon.engine.rendering.factories

import com.danhkenyon.engine.RenderAPI
import com.danhkenyon.engine.rendering.opengl.resources.OpenGLMesh
import com.danhkenyon.engine.rendering.resources.mesh.*

object MeshFactory {

    fun create(
        renderAPI: RenderAPI,
        data: MeshData
    ): Mesh {
        return when (renderAPI) {
            RenderAPI.OPENGL -> OpenGLMesh(data)
            RenderAPI.VULKAN -> throw UnsupportedOperationException(
                "Vulkan mesh creation is not implemented yet."
            )
        }
    }
}