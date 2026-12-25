package com.danhkenyon.engine.rendering.opengl.resources

import com.danhkenyon.engine.rendering.resources.texture.*
import org.lwjgl.opengl.GL11
import org.lwjgl.opengl.GL12
import org.lwjgl.opengl.GL13
import org.lwjgl.opengl.GL30

class OpenGLTexture(data: TextureData, config: TextureConfig = TextureConfig()) : Texture {
    private var textureId = 0
    internal val handle: Int get() = textureId
    private var disposed = false

    override val width: Int = data.width
    override val height: Int = data.height

    override val isDisposed: Boolean
        get() = disposed

    init {
        textureId = GL11.glGenTextures()

        try {
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, textureId)
            val previousAlignment = GL11.glGetInteger(GL11.GL_UNPACK_ALIGNMENT)

            try {
                GL11.glPixelStorei(GL11.GL_UNPACK_ALIGNMENT, 1)
                GL11.glTexImage2D(
                    GL11.GL_TEXTURE_2D,
                    0,
                    GL11.GL_RGBA8,
                    width,
                    height,
                    0,
                    GL11.GL_RGBA,
                    GL11.GL_UNSIGNED_BYTE,
                    data.pixels
                )
            } finally {
                GL11.glPixelStorei(
                    GL11.GL_UNPACK_ALIGNMENT,
                    previousAlignment
                )
            }

            GL11.glTexParameteri(
                GL11.GL_TEXTURE_2D,
                GL11.GL_TEXTURE_MIN_FILTER,
                getOpenGLFilter(config.minFilter)
            )

            GL11.glTexParameteri(
                GL11.GL_TEXTURE_2D,
                GL11.GL_TEXTURE_MAG_FILTER,
                getOpenGLFilter(config.magFilter)
            )

            GL11.glTexParameteri(
                GL11.GL_TEXTURE_2D,
                GL11.GL_TEXTURE_WRAP_S,
                getOpenGLWrap(config.wrapS)
            )

            GL11.glTexParameteri(
                GL11.GL_TEXTURE_2D,
                GL11.GL_TEXTURE_WRAP_T,
                getOpenGLWrap(config.wrapT)
            )

            if (config.generateMipmaps) {
                GL30.glGenerateMipmap(GL11.GL_TEXTURE_2D)
            }
        } catch (exception: Exception) {
            GL11.glDeleteTextures(textureId)
            textureId = 0
            disposed = true
            throw exception
        } finally {
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, 0)
        }
    }

    override fun bind(unit: Int) {
        checkNotDisposed()
        require(unit >= 0) { "Texture unit cannot be negative." }

        GL13.glActiveTexture(GL13.GL_TEXTURE0 + unit)
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, textureId)
    }

    override fun unbind(unit: Int) {
        checkNotDisposed()
        require(unit >= 0) { "Texture unit cannot be negative." }

        GL13.glActiveTexture(GL13.GL_TEXTURE0 + unit)
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, 0)
    }

    override fun dispose() {
        if (disposed) return

        GL11.glDeleteTextures(textureId)
        textureId = 0
        disposed = true
    }

    private fun getOpenGLFilter(filter: TextureFilter): Int {
        return when (filter) {
            TextureFilter.NEAREST -> GL11.GL_NEAREST
            TextureFilter.LINEAR -> GL11.GL_LINEAR
        }
    }

    private fun getOpenGLWrap(wrap: TextureWrap): Int {
        return when (wrap) {
            TextureWrap.REPEAT -> GL11.GL_REPEAT
            TextureWrap.CLAMP_TO_EDGE -> GL12.GL_CLAMP_TO_EDGE
            TextureWrap.MIRRORED_REPEAT -> GL14_MIRRORED_REPEAT
        }
    }

    private fun checkNotDisposed() {
        check(!disposed) {
            "Texture has already been disposed."
        }
    }

    private companion object {
        const val GL14_MIRRORED_REPEAT = 0x8370
    }
}