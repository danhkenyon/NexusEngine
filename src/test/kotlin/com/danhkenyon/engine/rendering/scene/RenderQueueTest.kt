package com.danhkenyon.engine.rendering.scene

import com.danhkenyon.engine.rendering.RenderCommandExecutor
import com.danhkenyon.engine.rendering.resources.ShaderProgram
import com.danhkenyon.engine.rendering.resources.mesh.Mesh
import com.danhkenyon.engine.rendering.resources.texture.Material
import com.danhkenyon.engine.scene.Matrix4
import kotlin.test.Test
import kotlin.test.assertEquals

class RenderQueueTest {
    private class FakeMesh : Mesh {
        override val vertexCount = 3
        override val indexCount = 0
        override val isIndexed = false
        override val isDisposed = false
        override fun render(executor: RenderCommandExecutor) = Unit
        override fun dispose() = Unit
    }

    private class FakeShader : ShaderProgram {
        override val isDisposed = false
        override fun bind() = Unit
        override fun unbind() = Unit
        override fun setInt(name: String, value: Int) = Unit
        override fun setFloat(name: String, value: Float) = Unit
        override fun setVec2(name: String, x: Float, y: Float) = Unit
        override fun setVec3(name: String, x: Float, y: Float, z: Float) = Unit
        override fun setVec4(name: String, x: Float, y: Float, z: Float, w: Float) = Unit
        override fun setMatrix4(name: String, values: FloatArray, transpose: Boolean) = Unit
        override fun dispose() = Unit
    }

    @Test
    fun `opaque items sort by render order and preserve insertion order`() {
        val material = Material(FakeShader())
        val mesh = FakeMesh()
        val queue = RenderQueue(listOf(
            item(1, material, mesh, RenderLayer.OPAQUE, 2, 0f, 0),
            item(2, material, mesh, RenderLayer.OPAQUE, 1, 0f, 1),
            item(3, material, mesh, RenderLayer.OPAQUE, 1, 0f, 2)
        ))
        assertEquals(listOf(2L, 3L, 1L), queue.opaque.map { it.entityId })
    }

    @Test
    fun `transparent items sort far to near within render order`() {
        val material = Material(FakeShader())
        val mesh = FakeMesh()
        val queue = RenderQueue(listOf(
            item(1, material, mesh, RenderLayer.TRANSPARENT, 0, 4f, 0),
            item(2, material, mesh, RenderLayer.TRANSPARENT, 0, 25f, 1),
            item(3, material, mesh, RenderLayer.TRANSPARENT, 1, 100f, 2)
        ))
        assertEquals(listOf(3L, 2L, 1L), queue.transparent.map { it.entityId })
        assertEquals(3, queue.size)
    }

    private fun item(id: Long, material: Material, mesh: Mesh, layer: RenderLayer,
                     order: Int, distance: Float, insertion: Int) =
        RenderItem(id, Matrix4.IDENTITY, material, mesh, layer, order, distance, insertion)
}
