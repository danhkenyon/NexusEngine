package com.danhkenyon.engine.assets

import com.danhkenyon.engine.RenderAPI
import com.danhkenyon.engine.rendering.resources.ShaderProgram
import com.danhkenyon.engine.rendering.opengl.resources.OpenGLShaderProgram

object ShaderAssetLoader {
    fun load(renderAPI: RenderAPI, vertexPath: AssetPath, fragmentPath: AssetPath): ShaderProgram {
        val vertexSource = AssetIO.readText(vertexPath)
        val fragmentSource = AssetIO.readText(fragmentPath)

        return createFromSource(
            renderAPI = renderAPI,
            vertexSource = vertexSource,
            fragmentSource = fragmentSource
        )
    }

    fun createFromSource(renderAPI: RenderAPI, vertexSource: String, fragmentSource: String): ShaderProgram {
        require(vertexSource.isNotBlank()) { "Vertex shader source cannot be empty" }
        require(fragmentSource.isNotBlank()) { "Fragment shader source cannot be empty" }

        return when (renderAPI) {
            RenderAPI.OPENGL -> {
                OpenGLShaderProgram(
                    vertexSource,
                    fragmentSource
                )
            }

            RenderAPI.VULKAN -> {
                throw UnsupportedOperationException("Vulkan shader loading is not implemented yet")
            }
        }
    }
}