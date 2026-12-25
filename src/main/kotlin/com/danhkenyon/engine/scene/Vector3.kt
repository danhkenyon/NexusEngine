package com.danhkenyon.engine.scene

/** Dependency-free vector type for local-space engine transforms. */
data class Vector3(
    val x: Float = 0f,
    val y: Float = 0f,
    val z: Float = 0f
) {
    operator fun plus(other: Vector3) = Vector3(x + other.x, y + other.y, z + other.z)
    operator fun minus(other: Vector3) = Vector3(x - other.x, y - other.y, z - other.z)
    operator fun times(scalar: Float) = Vector3(x * scalar, y * scalar, z * scalar)

    companion object {
        val ZERO = Vector3()
        val ONE = Vector3(1f, 1f, 1f)
    }
}

/** Local-space transform. Rotation is expressed in degrees on each axis. */
data class Transform(
    var position: Vector3 = Vector3.ZERO,
    var rotation: Vector3 = Vector3.ZERO,
    var scale: Vector3 = Vector3.ONE
)
