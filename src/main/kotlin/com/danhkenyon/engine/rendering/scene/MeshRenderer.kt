package com.danhkenyon.engine.rendering.scene

import com.danhkenyon.engine.rendering.resources.mesh.Mesh
import com.danhkenyon.engine.rendering.resources.texture.Material
import com.danhkenyon.engine.scene.Component

/** Renders a mesh using a material. GPU resources remain owned by the caller/asset manager. */
open class MeshRenderer(
    var mesh: Mesh,
    var material: Material,
    var layer: RenderLayer = RenderLayer.OPAQUE,
    var renderOrder: Int = 0
) : Component() {
    var visible: Boolean = true
}

/** Opaque geometry is depth-tested; transparent geometry is sorted back-to-front. */
enum class RenderLayer {
    OPAQUE,
    TRANSPARENT
}
