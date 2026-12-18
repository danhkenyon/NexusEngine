package com.danhkenyon.engine.rendering.opengl.resources

import com.danhkenyon.engine.rendering.resources.*
import org.lwjgl.opengl.GL11.*
import org.lwjgl.opengl.GL15.GL_ELEMENT_ARRAY_BUFFER
import org.lwjgl.opengl.GL15.glBindBuffer
import org.lwjgl.opengl.GL20.*
import org.lwjgl.opengl.GL30.*

class OpenGLVertexArray : VertexArray {

    private var arrayId: Int = 0

    private val vertexBuffers = mutableListOf<VertexBuffer>()

    override var indexBuffer: IndexBuffer? = null
        private set

    override var isDisposed: Boolean = false
        private set

    init {
        arrayId = glGenVertexArrays()

        check(arrayId != 0) {
            "Failed to create OpenGL vertex array."
        }
    }

    override fun bind() {
        checkNotDisposed()

        glBindVertexArray(arrayId)
    }

    override fun unbind() {
        checkNotDisposed()

        glBindVertexArray(0)
    }

    override fun setVertexBuffer(
        buffer: VertexBuffer,
        layout: VertexLayout
    ) {
        checkNotDisposed()

        check(!buffer.isDisposed) {
            "Cannot attach a disposed vertex buffer."
        }

        bind()
        buffer.bind()

        for (attribute in layout.attributes) {
            val location = attribute.location
            val components = attribute.componentCount
            val type = attribute.type.toOpenGL()
            val normalized = attribute.normalized
            val stride = layout.stride
            val offset = layout.getOffset(attribute).toLong()

            glEnableVertexAttribArray(location)
            glVertexAttribPointer(
                location,
                components,
                type,
                normalized,
                stride,
                offset
            )

        }

        if (buffer !in vertexBuffers) {
            vertexBuffers.add(buffer)
        }

        unbind()
    }

    override fun setIndexBuffer(buffer: IndexBuffer) {
        checkNotDisposed()

        check(!buffer.isDisposed) {
            "Cannot attach a disposed index buffer."
        }

        bind()
        buffer.bind()

        indexBuffer = buffer

        unbind()
    }

    override fun dispose() {
        if (isDisposed) return

        glDeleteVertexArrays(arrayId)

        arrayId = 0
        indexBuffer = null
        vertexBuffers.clear()

        isDisposed = true
    }

    private fun checkNotDisposed() {
        check(!isDisposed) {
            "Vertex array has already been disposed."
        }
    }

    private fun VertexDataType.toOpenGL(): Int = when (this) {
        VertexDataType.BYTE -> GL_BYTE
        VertexDataType.UNSIGNED_BYTE -> GL_UNSIGNED_BYTE
        VertexDataType.SHORT -> GL_SHORT
        VertexDataType.UNSIGNED_SHORT -> GL_UNSIGNED_SHORT
        VertexDataType.INT -> GL_INT
        VertexDataType.UNSIGNED_INT -> GL_UNSIGNED_INT
        VertexDataType.FLOAT -> GL_FLOAT
    }
}