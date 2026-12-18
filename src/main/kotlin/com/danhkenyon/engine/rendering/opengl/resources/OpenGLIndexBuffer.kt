package com.danhkenyon.engine.rendering.opengl.resources

import com.danhkenyon.engine.rendering.resources.BufferUsage
import com.danhkenyon.engine.rendering.resources.IndexBuffer
import org.lwjgl.BufferUtils
import org.lwjgl.opengl.GL15.*

class OpenGLIndexBuffer(
    indices: IntArray = intArrayOf(),
    private val usage: BufferUsage = BufferUsage.STATIC
) : IndexBuffer {
    private var bufferId: Int = 0
    override var indexCount: Int = 0
        private set
    override var isDisposed: Boolean = false
        private set

    init {
        bufferId = glGenBuffers()

        check(bufferId != 0) { "Failed to create OpenGL index buffer." }

        if (indices.isNotEmpty()) setData(indices)
    }

    override fun bind() {
        checkNotDisposed()

        glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, bufferId)
    }

    override fun unbind() {
        checkNotDisposed()

        glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, 0)
    }

    override fun setData(indices: IntArray) {
        checkNotDisposed()

        val buffer = BufferUtils.createIntBuffer(indices.size)
        buffer.put(indices).flip()

        bind()

        glBufferData(
            GL_ELEMENT_ARRAY_BUFFER,
            buffer,
            usage.toOpenGL()
        )

        indexCount = indices.size
    }

    override fun dispose() {
        if (isDisposed) return

        glDeleteBuffers(bufferId)

        bufferId = 0
        indexCount = 0
        isDisposed = true
    }

    private fun checkNotDisposed() {
        check(!isDisposed) {
            "Index buffer has already been disposed."
        }
    }

    private fun BufferUsage.toOpenGL(): Int =
        when (this) {
            BufferUsage.STATIC -> GL_STATIC_DRAW
            BufferUsage.DYNAMIC -> GL_DYNAMIC_DRAW
            BufferUsage.STREAM -> GL_STREAM_DRAW
        }
}