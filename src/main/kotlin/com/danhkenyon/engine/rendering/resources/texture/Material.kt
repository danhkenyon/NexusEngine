package com.danhkenyon.engine.rendering.resources.texture

import com.danhkenyon.engine.rendering.resources.ShaderProgram

class Material(
    val shader: ShaderProgram,
    private val tintUniform: String = "uTint"
) {

    private val textures = LinkedHashMap<String, Texture>()

    var tintRed: Float = 1.0f
    var tintGreen: Float = 1.0f
    var tintBlue: Float = 1.0f
    var tintAlpha: Float = 1.0f

    fun setTexture(
        uniformName: String,
        texture: Texture
    ) {
        require(uniformName.isNotBlank()) {
            "Texture uniform name cannot be blank."
        }

        check(!texture.isDisposed) {
            "Cannot assign a disposed texture."
        }

        textures[uniformName] = texture
    }

    fun removeTexture(uniformName: String) {
        textures.remove(uniformName)
    }

    fun bind() {
        check(!shader.isDisposed) {
            "Cannot bind a material with a disposed shader."
        }

        require(
            tintRed in 0f..1f &&
                    tintGreen in 0f..1f &&
                    tintBlue in 0f..1f &&
                    tintAlpha in 0f..1f
        ) {
            "Material tint values must be between 0 and 1."
        }

        shader.bind()

        try {
            shader.setVec4(
                tintUniform,
                tintRed,
                tintGreen,
                tintBlue,
                tintAlpha
            )

            textures.entries.forEachIndexed { unit, entry ->
                val texture = entry.value

                check(!texture.isDisposed) {
                    "Texture '${entry.key}' has been disposed."
                }

                texture.bind(unit)
                shader.setInt(entry.key, unit)
            }
        } catch (exception: Exception) {
            shader.unbind()
            throw exception
        }
    }

    fun unbind() {
        textures.values.forEachIndexed { unit, texture ->
            if (!texture.isDisposed) {
                texture.unbind(unit)
            }
        }

        shader.unbind()
    }
}