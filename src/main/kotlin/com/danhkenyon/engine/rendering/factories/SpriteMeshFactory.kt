package com.danhkenyon.engine.rendering.factories

import com.danhkenyon.engine.rendering.resources.PrimitiveType
import com.danhkenyon.engine.rendering.resources.VertexAttribute
import com.danhkenyon.engine.rendering.resources.VertexLayout
import com.danhkenyon.engine.rendering.resources.mesh.MeshData

/** Creates a centred XY-plane quad with UVs, ready for an orthographic 2D camera. */
object SpriteMeshFactory {
    fun createQuadData(width: Float = 1f, height: Float = 1f): MeshData {
        require(width > 0f && width.isFinite()) { "Sprite width must be positive and finite." }
        require(height > 0f && height.isFinite()) { "Sprite height must be positive and finite." }
        val x = width / 2f
        val y = height / 2f
        return MeshData(
            vertices = floatArrayOf(
                -x, -y, 0f, 0f, 0f,
                 x, -y, 0f, 1f, 0f,
                 x,  y, 0f, 1f, 1f,
                -x,  y, 0f, 0f, 1f
            ),
            layout = VertexLayout(listOf(VertexAttribute(0, 3), VertexAttribute(1, 2))),
            indices = intArrayOf(0, 1, 2, 2, 3, 0),
            primitiveType = PrimitiveType.TRIANGLES
        )
    }
}
