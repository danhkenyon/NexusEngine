package com.danhkenyon.engine.physics2d

import com.danhkenyon.engine.scene.Component

/** Axis-aligned rectangular collider; entity rotation is included in its world AABB. */
open class Collider2D(
    var width: Float = 1f,
    var height: Float = 1f,
    var offset: Vector2 = Vector2.ZERO,
    var isTrigger: Boolean = false
) : Component() {
    init {
        require(width > 0f && width.isFinite())
        require(height > 0f && height.isFinite())
    }

    open fun onCollisionEnter(other: Collider2D) {}
    open fun onCollisionExit(other: Collider2D) {}
}
