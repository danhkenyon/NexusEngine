package com.danhkenyon.engine.rendering

import com.danhkenyon.engine.rendering.resources.*

data class DrawCommand(
    val vertexArray: VertexArray,
    val primitiveType: PrimitiveType = PrimitiveType.TRIANGLES,
    val vertexCount: Int = 0,
    val firstVertex: Int = 0,
    val indexCount: Int = 0,
    val indexOffsetBytes: Long = 0L
) {
    val isIndexed: Boolean
        get() = indexCount > 0

    init {
        require(vertexCount >= 0) { "Vertex count cannot be negative." }
        require(firstVertex >= 0) { "First vertex cannot be negative." }
        require(indexCount >= 0) { "Index count cannot be negative." }
        require(indexOffsetBytes >= 0L) { "Index offset cannot be negative." }
        require(indexOffsetBytes % Int.SIZE_BYTES == 0L) { "Index offset must be aligned to a 32-bit index." }
        require(!isIndexed || firstVertex == 0) { "firstVertex is only valid for non-indexed drawing." }
        require((vertexCount > 0 && indexCount == 0) || (vertexCount == 0 && indexCount > 0)) {
            "A draw command must specify either vertexCount or indexCount."
        }
    }

    companion object {
        fun arrays(
            vertexArray: VertexArray,
            vertexCount: Int,
            primitiveType: PrimitiveType = PrimitiveType.TRIANGLES,
            firstVertex: Int = 0
        ) = DrawCommand(
            vertexArray = vertexArray,
            primitiveType = primitiveType,
            vertexCount = vertexCount,
            firstVertex = firstVertex
        )

        fun indexed(
            vertexArray: VertexArray,
            indexCount: Int,
            primitiveType: PrimitiveType = PrimitiveType.TRIANGLES,
            indexOffsetBytes: Long = 0L
        ) = DrawCommand(
            vertexArray = vertexArray,
            primitiveType = primitiveType,
            indexCount = indexCount,
            indexOffsetBytes = indexOffsetBytes
        )
    }
}