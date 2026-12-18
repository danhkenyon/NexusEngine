package com.danhkenyon.engine.rendering.resources

data class VertexAttribute(
    val location: Int,
    val componentCount: Int,
    val type: VertexDataType = VertexDataType.FLOAT,
    val normalized: Boolean = false
) {
    init {
        require(location >= 0) { "Vertex attribute location cannot be negative." }
        require(componentCount in 1..4) { "Vertex attribute component count must be between 1 and 4." }
    }

    val sizeInBytes: Int
        get() = componentCount * type.byteSize
}