package com.danhkenyon.engine.rendering.scene

import com.danhkenyon.engine.rendering.RenderCommandExecutor
import com.danhkenyon.engine.scene.Camera
import com.danhkenyon.engine.scene.Scene
import com.danhkenyon.engine.scene.Vector3

/** Backend hook for alpha blending/depth-write state. Opaque-only backends can use the no-op implementation. */
interface TransparencyController {
    fun beginTransparent()
    fun endTransparent()

    companion object {
        val NONE = object : TransparencyController {
            override fun beginTransparent() = Unit
            override fun endTransparent() = Unit
        }
    }
}

data class SceneRenderStats(val submitted: Int, val opaque: Int, val transparent: Int, val skipped: Int)

/**
 * Renderer-neutral scene traversal and submission. The supplied executor and transparency
 * controller are backend-specific, while camera selection, transforms and sorting are shared.
 */
class SceneRenderer(
    private val executor: RenderCommandExecutor,
    private val transparency: TransparencyController = TransparencyController.NONE
) {
    fun render(scene: Scene, viewportWidth: Int, viewportHeight: Int): SceneRenderStats {
        require(viewportWidth > 0 && viewportHeight > 0) { "Viewport dimensions must be positive." }
        val camera = scene.primaryCamera ?: return SceneRenderStats(0, 0, 0, 0)
        val cameraEntity = camera.entity ?: return SceneRenderStats(0, 0, 0, 0)
        val aspect = viewportWidth.toFloat() / viewportHeight.toFloat()
        val view = camera.viewMatrix()
        val projection = camera.projectionMatrix(aspect)
        val cameraPosition = cameraEntity.worldPosition

        val items = mutableListOf<RenderItem>()
        var skipped = 0
        var insertion = 0
        for (entity in scene.entities) {
            if (!entity.isActiveInHierarchy) continue
            for (renderer in entity.components.filterIsInstance<MeshRenderer>()) {
                val order = insertion++
                if (!renderer.enabled || !renderer.visible || !renderer.isAttached ||
                    renderer.mesh.isDisposed || renderer.material.shader.isDisposed) {
                    skipped++
                    continue
                }
                val position = entity.worldPosition
                val delta = position - cameraPosition
                val distanceSquared = delta.x * delta.x + delta.y * delta.y + delta.z * delta.z
                items += RenderItem(entity.id, entity.worldMatrix, renderer.material, renderer.mesh,
                    renderer.layer, renderer.renderOrder, distanceSquared, order)
            }
        }

        val queue = RenderQueue(items)
        queue.opaque.forEach { draw(it, view, projection) }
        if (queue.transparent.isNotEmpty()) {
            transparency.beginTransparent()
            try {
                queue.transparent.forEach { draw(it, view, projection) }
            } finally {
                transparency.endTransparent()
            }
        }
        return SceneRenderStats(queue.size, queue.opaque.size, queue.transparent.size, skipped)
    }

    private fun draw(item: RenderItem, view: com.danhkenyon.engine.scene.Matrix4,
                     projection: com.danhkenyon.engine.scene.Matrix4) {
        val material = item.material
        val shader = material.shader
        material.bind()
        try {
            shader.setMatrix4("uModel", item.modelMatrix.toFloatArray())
            shader.setMatrix4("uView", view.toFloatArray())
            shader.setMatrix4("uProjection", projection.toFloatArray())
            shader.setMatrix4("uViewProjection", (projection * view).toFloatArray())
            item.mesh.render(executor)
        } finally {
            material.unbind()
        }
    }
}
