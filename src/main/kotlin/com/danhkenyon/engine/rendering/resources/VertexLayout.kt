package com.danhkenyon.engine.rendering.resources

class VertexLayout(attributes: List<VertexAttribute>) {
    val attributes: List<VertexAttribute> = attributes.toList()
    val stride: Int

    init {
        require(attributes.isNotEmpty()) { "Vertex layout must contain at least one attribute." }
        require(attributes.map { it.location }.distinct().size == attributes.size) {
            "Vertex attribute locations must be unique."
        }

        stride = attributes.sumOf {
            it.sizeInBytes
        }
    }

    fun getOffset(attribute: VertexAttribute): Int {
        val index = attributes.indexOf(attribute)
        require(index >= 0) { "Attribute does not belong to this vertex layout." }
        return attributes.take(index).sumOf { it.sizeInBytes }
    }
}