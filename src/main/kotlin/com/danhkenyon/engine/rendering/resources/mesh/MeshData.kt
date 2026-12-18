package com.danhkenyon.engine.rendering.resources.mesh

import com.danhkenyon.engine.rendering.resources.*

data class MeshData(
    val vertices: FloatArray,
    val layout: VertexLayout,
    val indices: IntArray? = null,
    val primitiveType: PrimitiveType = PrimitiveType.TRIANGLES
) {
    val vertexCount: Int

    init {
        require(vertices.isNotEmpty()) {
            "Mesh must contain vertex data."
        }

        require(layout.stride > 0) {
            "Vertex layout stride must be positive."
        }

        require(layout.attributes.all {
            it.type == VertexDataType.FLOAT
        }) {
            "MeshData currently supports FLOAT vertex attributes only."
        }

        require(layout.stride % Float.SIZE_BYTES == 0) {
            "Vertex layout stride must be divisible by four."
        }

        val floatsPerVertex = layout.stride / Float.SIZE_BYTES

        require(vertices.size % floatsPerVertex == 0) {
            "Vertex data size does not match the vertex layout."
        }

        vertexCount = vertices.size / floatsPerVertex

        indices?.let { data ->
            require(data.isNotEmpty()) {
                "Index data cannot be empty."
            }

            require(data.all { it >= 0 && it < vertexCount }) {
                "Mesh contains an index outside the vertex range."
            }
        }
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as MeshData

        if (vertexCount != other.vertexCount) return false
        if (!vertices.contentEquals(other.vertices)) return false
        if (layout != other.layout) return false
        if (!indices.contentEquals(other.indices)) return false
        if (primitiveType != other.primitiveType) return false

        return true
    }
    override fun hashCode(): Int {
        var result = vertexCount
        result = 31 * result + vertices.contentHashCode()
        result = 31 * result + layout.hashCode()
        result = 31 * result + (indices?.contentHashCode() ?: 0)
        result = 31 * result + primitiveType.hashCode()
        return result
    }
}