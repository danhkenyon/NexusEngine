package com.danhkenyon.engine.rendering.opengl.resources

import com.danhkenyon.engine.rendering.resources.BufferUsage
import com.danhkenyon.engine.rendering.resources.VertexBuffer
import org.lwjgl.opengl.GL15.*
import java.nio.ByteBuffer

class OpenGLVertexBuffer(
    initialSize: Int = 0,
    private val usage: BufferUsage = BufferUsage.STATIC
) : VertexBuffer {
    private var bufferId: Int = 0
    override var sizeInBytes: Int = 0
        private set
    override var isDisposed: Boolean = false
        private set

    init {
        require(initialSize >= 0) { "Initial buffer size cannot be negative." }
        bufferId = glGenBuffers()

        check(bufferId != 0) { "Failed to create OpenGL vertex buffer." }
        if (initialSize > 0) allocate(initialSize)
    }

    override fun bind() {
        checkNotDisposed()
        glBindBuffer(GL_ARRAY_BUFFER, bufferId)
    }
    override fun unbind() {
        checkNotDisposed()
        glBindBuffer(GL_ARRAY_BUFFER, 0)
    }

    override fun setData(data: ByteBuffer) {
        checkNotDisposed()

        val dataSize = data.remaining()

        bind()

        glBufferData(
            GL_ARRAY_BUFFER,
            data,
            usage.toOpenGL()
        )

        sizeInBytes = dataSize
    }

    override fun allocate(sizeInBytes: Int) {
        checkNotDisposed()

        require(sizeInBytes >= 0) { "Buffer size cannot be negative." }

        bind()

        glBufferData(
            GL_ARRAY_BUFFER,
            sizeInBytes.toLong(),
            usage.toOpenGL()
        )

        this.sizeInBytes = sizeInBytes
    }

    override fun dispose() {
        if (isDisposed) return

        glDeleteBuffers(bufferId)

        bufferId = 0
        sizeInBytes = 0
        isDisposed = true
    }

    private fun checkNotDisposed() {
        check(!isDisposed) { "Vertex buffer has already been disposed." }
    }

    private fun BufferUsage.toOpenGL(): Int = when (this) {
        BufferUsage.STATIC -> GL_STATIC_DRAW
        BufferUsage.DYNAMIC -> GL_DYNAMIC_DRAW
        BufferUsage.STREAM -> GL_STREAM_DRAW
    }
}