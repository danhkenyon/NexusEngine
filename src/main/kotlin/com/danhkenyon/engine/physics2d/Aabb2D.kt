package com.danhkenyon.engine.physics2d

/** Axis-aligned bounds in world-space XY coordinates. */
data class Aabb2D(val min: Vector2, val max: Vector2) {
    init {
        require(min.x <= max.x && min.y <= max.y) { "AABB minimum must not exceed maximum." }
    }

    fun overlaps(other: Aabb2D): Boolean =
        min.x < other.max.x && max.x > other.min.x &&
            min.y < other.max.y && max.y > other.min.y

    fun overlap(other: Aabb2D): Vector2 = Vector2(
        (minOf(max.x, other.max.x) - maxOf(min.x, other.min.x)).coerceAtLeast(0f),
        (minOf(max.y, other.max.y) - maxOf(min.y, other.min.y)).coerceAtLeast(0f)
    )
}
