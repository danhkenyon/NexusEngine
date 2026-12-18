package com.danhkenyon.engine.assets

import com.danhkenyon.engine.RenderAPI
import com.danhkenyon.engine.rendering.resources.ShaderProgram
import com.danhkenyon.engine.rendering.opengl.resources.OpenGLShaderProgram

object ShaderAssetLoader {

    fun load(
        renderAPI: RenderAPI,
        vertexPath: AssetPath,
        fragmentPath: AssetPath
    ): ShaderProgram {
        val vertexSource = AssetIO.readText(vertexPath)
        val fragmentSource = AssetIO.readText(fragmentPath)

        return when (renderAPI) {
            RenderAPI.OPENGL -> {
                OpenGLShaderProgram(
                    vertexSource,
                    fragmentSource
                )
            }
            RenderAPI.VULKAN -> {
                throw UnsupportedOperationException(
                    "Vulkan shader loading is not implemented yet"
                )
            }
        }
    }
}