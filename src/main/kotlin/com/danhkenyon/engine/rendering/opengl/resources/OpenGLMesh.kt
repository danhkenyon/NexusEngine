package com.danhkenyon.engine.rendering.opengl.resources

import com.danhkenyon.engine.rendering.*
import com.danhkenyon.engine.rendering.resources.mesh.*
import org.lwjgl.BufferUtils

class OpenGLMesh(data: MeshData) : Mesh {
    private var disposed = false
    private var vertexArray: OpenGLVertexArray? = null
    private var vertexBuffer: OpenGLVertexBuffer? = null
    private var indexBuffer: OpenGLIndexBuffer? = null

    private val drawCommand: DrawCommand
    override val vertexCount: Int = data.vertexCount
    override val indexCount: Int = data.indices?.size ?: 0

    override val isIndexed: Boolean
        get() = indexCount > 0

    override val isDisposed: Boolean
        get() = disposed

    init {
        try {
            val vertex = createVertexBuffer(data)
            vertexBuffer = vertex

            val array = OpenGLVertexArray()
            vertexArray = array

            array.setVertexBuffer(
                buffer = vertex,
                layout = data.layout
            )

            val indices = data.indices

            if (indices != null) {
                array.bind()

                val index = try {
                    OpenGLIndexBuffer(indices)
                } finally {
                    array.unbind()
                }

                indexBuffer = index
                array.setIndexBuffer(index)
            }

            drawCommand = if (indices != null) {
                DrawCommand.indexed(
                    vertexArray = array,
                    indexCount = indices.size,
                    primitiveType = data.primitiveType
                )
            } else {
                DrawCommand.arrays(
                    vertexArray = array,
                    vertexCount = data.vertexCount,
                    primitiveType = data.primitiveType
                )
            }
        } catch (exception: Exception) {
            disposeResources()
            disposed = true
            throw exception
        }
    }

    private fun createVertexBuffer(
        data: MeshData
    ): OpenGLVertexBuffer {
        val byteBuffer = BufferUtils.createByteBuffer(
            data.vertices.size * Float.SIZE_BYTES
        )

        byteBuffer.asFloatBuffer().put(data.vertices)

        val buffer = OpenGLVertexBuffer()

        try {
            buffer.setData(byteBuffer)
            return buffer
        } catch (exception: Exception) {
            buffer.dispose()
            throw exception
        }
    }

    override fun render(executor: RenderCommandExecutor) {
        check(!disposed) {
            "Cannot render a disposed mesh."
        }

        executor.execute(drawCommand)
    }

    override fun dispose() {
        if (disposed) return

        disposeResources()
        disposed = true
    }

    private fun disposeResources() {
        vertexArray?.dispose()
        vertexArray = null

        indexBuffer?.dispose()
        indexBuffer = null

        vertexBuffer?.dispose()
        vertexBuffer = null
    }
}