package com.danhkenyon.engine.rendering.scene

import com.danhkenyon.engine.rendering.resources.mesh.Mesh
import com.danhkenyon.engine.rendering.resources.texture.Material
import com.danhkenyon.engine.scene.Matrix4

data class RenderItem(
    val entityId: Long,
    val modelMatrix: Matrix4,
    val material: Material,
    val mesh: Mesh,
    val layer: RenderLayer,
    val renderOrder: Int,
    val cameraDistanceSquared: Float,
    val insertionOrder: Int
)

/** Stable, deterministic render ordering with transparent objects drawn far-to-near. */
class RenderQueue(items: Iterable<RenderItem>) {
    val opaque: List<RenderItem>
    val transparent: List<RenderItem>

    init {
        val snapshot = items.toList()
        opaque = snapshot.filter { it.layer == RenderLayer.OPAQUE }
            .sortedWith(compareBy<RenderItem> { it.renderOrder }.thenBy { it.insertionOrder })
        transparent = snapshot.filter { it.layer == RenderLayer.TRANSPARENT }
            .sortedWith(compareBy<RenderItem> { it.renderOrder }.thenByDescending { it.cameraDistanceSquared }
                .thenBy { it.insertionOrder })
    }

    val size: Int get() = opaque.size + transparent.size
}
