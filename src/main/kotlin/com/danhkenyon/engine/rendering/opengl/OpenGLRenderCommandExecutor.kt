package com.danhkenyon.engine.rendering.opengl

import com.danhkenyon.engine.rendering.DrawCommand
import com.danhkenyon.engine.rendering.RenderCommandExecutor
import com.danhkenyon.engine.rendering.resources.PrimitiveType
import org.lwjgl.opengl.GL11
import org.lwjgl.opengl.GL30

class OpenGLRenderCommandExecutor : RenderCommandExecutor {
    override fun execute(command: DrawCommand) {
        val vertexArray = command.vertexArray

        check(!vertexArray.isDisposed) { "Cannot draw using a disposed vertex array." }

        vertexArray.bind()

        try {
            val mode = getOpenGLPrimitive(command.primitiveType)

            if (command.isIndexed) {
                val indexBuffer = vertexArray.indexBuffer
                    ?: throw IllegalStateException("Indexed drawing requires an index buffer.")
                check(!indexBuffer.isDisposed) { "Cannot draw using a disposed index buffer." }
                require(command.indexCount <= indexBuffer.indexCount) {
                    "Requested ${command.indexCount} indices, but the index buffer " +
                            "only contains ${indexBuffer.indexCount}."
                }

                val endOffset = command.indexOffsetBytes + command.indexCount.toLong() * Int.SIZE_BYTES

                require(endOffset <= indexBuffer.indexCount.toLong() * Int.SIZE_BYTES) {
                    "Indexed draw exceeds the index buffer bounds."
                }

                GL11.glDrawElements(
                    mode,
                    command.indexCount,
                    GL11.GL_UNSIGNED_INT,
                    command.indexOffsetBytes
                )
            } else {
                GL11.glDrawArrays(
                    mode,
                    command.firstVertex,
                    command.vertexCount
                )
            }
        } finally {
            vertexArray.unbind()
        }
    }

    private fun getOpenGLPrimitive(type: PrimitiveType): Int {
        return when (type) {
            PrimitiveType.POINTS -> GL11.GL_POINTS
            PrimitiveType.LINES -> GL11.GL_LINES
            PrimitiveType.LINE_STRIP -> GL11.GL_LINE_STRIP
            PrimitiveType.TRIANGLES -> GL11.GL_TRIANGLES
            PrimitiveType.TRIANGLE_STRIP -> GL11.GL_TRIANGLE_STRIP
            PrimitiveType.TRIANGLE_FAN -> GL11.GL_TRIANGLE_FAN
        }
    }
}