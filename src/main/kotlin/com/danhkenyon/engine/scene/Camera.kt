package com.danhkenyon.engine.scene

/** Projection mode supported by the built-in [Camera] component. */
enum class CameraProjection {
    PERSPECTIVE,
    ORTHOGRAPHIC
}

/**
 * Camera data component. It provides matrices but does not own or issue draw calls;
 * renderers and custom render passes remain responsible for consuming them.
 */
class Camera(
    var projection: CameraProjection = CameraProjection.PERSPECTIVE,
    var fieldOfViewDegrees: Float = 60f,
    var orthographicHeight: Float = 10f,
    var nearPlane: Float = 0.1f,
    var farPlane: Float = 1_000f,
    var isPrimary: Boolean = true
) : Component() {
    fun projectionMatrix(aspectRatio: Float): Matrix4 {
        require(nearPlane > 0f && farPlane > nearPlane && nearPlane.isFinite() && farPlane.isFinite()) {
            "Camera clipping planes must satisfy 0 < nearPlane < farPlane."
        }
        return when (projection) {
            CameraProjection.PERSPECTIVE ->
                Matrix4.perspective(fieldOfViewDegrees, aspectRatio, nearPlane, farPlane)
            CameraProjection.ORTHOGRAPHIC -> {
                require(orthographicHeight > 0f && orthographicHeight.isFinite()) {
                    "Orthographic height must be finite and positive."
                }
                require(aspectRatio > 0f && aspectRatio.isFinite()) {
                    "Aspect ratio must be finite and positive."
                }
                val halfHeight = orthographicHeight / 2f
                val halfWidth = halfHeight * aspectRatio
                Matrix4.orthographic(-halfWidth, halfWidth, -halfHeight, halfHeight, nearPlane, farPlane)
            }
        }
    }

    fun viewMatrix(): Matrix4 {
        val owner = entity ?: throw IllegalStateException("Camera must be attached to an entity before requesting its view matrix.")
        return owner.worldMatrix.inverse()
    }

    fun viewProjectionMatrix(aspectRatio: Float): Matrix4 =
        projectionMatrix(aspectRatio) * viewMatrix()
}
