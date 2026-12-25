package com.danhkenyon.engine.scene

import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan

/**
 * Immutable 4x4 matrix stored in column-major order, matching OpenGL uniforms.
 * Vectors are treated as column vectors and composition is right-to-left.
 */
class Matrix4 private constructor(private val values: FloatArray) {
    operator fun get(row: Int, column: Int): Float {
        require(row in 0..3 && column in 0..3)
        return values[column * 4 + row]
    }

    operator fun times(other: Matrix4): Matrix4 {
        val result = FloatArray(16)
        for (column in 0..3) {
            for (row in 0..3) {
                var value = 0f
                for (index in 0..3) value += this[row, index] * other[index, column]
                result[column * 4 + row] = value
            }
        }
        return Matrix4(result)
    }

    /** Transform a point (w=1), performing perspective division when needed. */
    fun transformPoint(point: Vector3): Vector3 {
        val x = this[0, 0] * point.x + this[0, 1] * point.y + this[0, 2] * point.z + this[0, 3]
        val y = this[1, 0] * point.x + this[1, 1] * point.y + this[1, 2] * point.z + this[1, 3]
        val z = this[2, 0] * point.x + this[2, 1] * point.y + this[2, 2] * point.z + this[2, 3]
        val w = this[3, 0] * point.x + this[3, 1] * point.y + this[3, 2] * point.z + this[3, 3]
        require(kotlin.math.abs(w) > 1e-7f) { "Cannot transform a point with a zero homogeneous coordinate." }
        return if (kotlin.math.abs(w - 1f) < 1e-7f) Vector3(x, y, z) else Vector3(x / w, y / w, z / w)
    }

    /** General 4x4 inverse using pivoted Gauss-Jordan elimination. */
    fun inverse(): Matrix4 {
        val augmented = Array(4) { row ->
            DoubleArray(8) { column ->
                when {
                    column < 4 -> this[row, column].toDouble()
                    column - 4 == row -> 1.0
                    else -> 0.0
                }
            }
        }

        for (pivotColumn in 0..3) {
            var pivotRow = pivotColumn
            for (row in pivotColumn + 1..3) {
                if (kotlin.math.abs(augmented[row][pivotColumn]) >
                    kotlin.math.abs(augmented[pivotRow][pivotColumn])) pivotRow = row
            }
            val pivot = augmented[pivotRow][pivotColumn]
            require(kotlin.math.abs(pivot) > 1e-12) { "Matrix is singular and cannot be inverted." }

            if (pivotRow != pivotColumn) {
                val temporary = augmented[pivotColumn]
                augmented[pivotColumn] = augmented[pivotRow]
                augmented[pivotRow] = temporary
            }

            val divisor = augmented[pivotColumn][pivotColumn]
            for (column in 0..7) augmented[pivotColumn][column] /= divisor

            for (row in 0..3) {
                if (row == pivotColumn) continue
                val factor = augmented[row][pivotColumn]
                for (column in 0..7) augmented[row][column] -= factor * augmented[pivotColumn][column]
            }
        }

        val result = FloatArray(16)
        for (row in 0..3) for (column in 0..3) {
            result[column * 4 + row] = augmented[row][column + 4].toFloat()
        }
        return Matrix4(result)
    }

    /** Returns a defensive copy suitable for ShaderProgram.setMatrix4. */
    fun toFloatArray(): FloatArray = values.copyOf()

    override fun equals(other: Any?): Boolean = other is Matrix4 && values.contentEquals(other.values)
    override fun hashCode(): Int = values.contentHashCode()
    override fun toString(): String = (0..3).joinToString(prefix = "Matrix4(", postfix = ")") { row ->
        (0..3).joinToString(prefix = "[", postfix = "]") { column -> this[row, column].toString() }
    }

    companion object {
        val IDENTITY: Matrix4
            get() = Matrix4(floatArrayOf(
                1f, 0f, 0f, 0f,
                0f, 1f, 0f, 0f,
                0f, 0f, 1f, 0f,
                0f, 0f, 0f, 1f
            ))

        fun translation(value: Vector3): Matrix4 = create().also {
            it[0, 3] = value.x; it[1, 3] = value.y; it[2, 3] = value.z
        }.build()

        fun scale(value: Vector3): Matrix4 = create().also {
            it[0, 0] = value.x; it[1, 1] = value.y; it[2, 2] = value.z
        }.build()

        fun rotationX(radians: Float): Matrix4 {
            val c = cos(radians); val s = sin(radians)
            return create().also { it[1, 1] = c; it[1, 2] = -s; it[2, 1] = s; it[2, 2] = c }.build()
        }

        fun rotationY(radians: Float): Matrix4 {
            val c = cos(radians); val s = sin(radians)
            return create().also { it[0, 0] = c; it[0, 2] = s; it[2, 0] = -s; it[2, 2] = c }.build()
        }

        fun rotationZ(radians: Float): Matrix4 {
            val c = cos(radians); val s = sin(radians)
            return create().also { it[0, 0] = c; it[0, 1] = -s; it[1, 0] = s; it[1, 1] = c }.build()
        }

        /** OpenGL right-handed perspective projection with a -Z forward view direction. */
        fun perspective(fieldOfViewDegrees: Float, aspectRatio: Float, near: Float, far: Float): Matrix4 {
            require(fieldOfViewDegrees > 0f && fieldOfViewDegrees < 180f)
            require(aspectRatio > 0f && aspectRatio.isFinite())
            require(near > 0f && far > near)
            val f = (1.0 / tan(Math.toRadians(fieldOfViewDegrees.toDouble()) / 2.0)).toFloat()
            return create().also {
                it[0, 0] = f / aspectRatio
                it[1, 1] = f
                it[2, 2] = (far + near) / (near - far)
                it[2, 3] = (2f * far * near) / (near - far)
                it[3, 2] = -1f
                it[3, 3] = 0f
            }.build()
        }

        /** OpenGL orthographic projection. */
        fun orthographic(left: Float, right: Float, bottom: Float, top: Float, near: Float, far: Float): Matrix4 {
            require(right > left && top > bottom && far > near)
            return create().also {
                it[0, 0] = 2f / (right - left)
                it[1, 1] = 2f / (top - bottom)
                it[2, 2] = -2f / (far - near)
                it[0, 3] = -(right + left) / (right - left)
                it[1, 3] = -(top + bottom) / (top - bottom)
                it[2, 3] = -(far + near) / (far - near)
            }.build()
        }

        private fun create(): MutableMatrix = MutableMatrix()

        private class MutableMatrix {
            private val values = floatArrayOf(
                1f, 0f, 0f, 0f,
                0f, 1f, 0f, 0f,
                0f, 0f, 1f, 0f,
                0f, 0f, 0f, 1f
            )
            operator fun set(row: Int, column: Int, value: Float) { values[column * 4 + row] = value }
            fun build(): Matrix4 = Matrix4(values)
        }
    }
}

/** Build a local model matrix using T * Rz * Ry * Rx * S (Euler angles in degrees). */
fun Transform.toMatrix(): Matrix4 {
    val radians = Math.PI.toFloat() / 180f
    return Matrix4.translation(position) *
        Matrix4.rotationZ(rotation.z * radians) *
        Matrix4.rotationY(rotation.y * radians) *
        Matrix4.rotationX(rotation.x * radians) *
        Matrix4.scale(scale)
}
