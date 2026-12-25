package com.danhkenyon.engine.rendering.scene

import com.danhkenyon.engine.rendering.resources.mesh.Mesh
import com.danhkenyon.engine.rendering.resources.texture.Material
import com.danhkenyon.engine.rendering.resources.texture.Texture

/**
 * Textured 2D quad renderer. Supply a quad from [com.danhkenyon.engine.rendering.factories.SpriteMeshFactory]
 * and a shader that consumes aPosition, aTexCoord, uModel/uView/uProjection, uTexture and uTint.
 */
class SpriteRenderer(
    mesh: Mesh,
    material: Material,
    texture: Texture,
    renderOrder: Int = 0
) : MeshRenderer(mesh, material, RenderLayer.TRANSPARENT, renderOrder) {
    var texture: Texture = texture
        set(value) {
            field = value
            material.setTexture("uTexture", value)
        }

    init {
        material.setTexture("uTexture", texture)
    }
}
