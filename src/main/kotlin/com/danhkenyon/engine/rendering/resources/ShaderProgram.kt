package com.danhkenyon.engine.rendering.resources

interface ShaderProgram : GPUResource {
    fun bind()
    fun unbind()

    fun setInt(name: String, value: Int)
    fun setFloat(name: String, value: Float)
    fun setVec2(name: String, x: Float, y: Float)
    fun setVec3(name: String, x: Float, y: Float, z: Float)
    fun setVec4(name: String, x: Float, y: Float, z: Float, w: Float)
    fun setMatrix4(name: String, values: FloatArray, transpose: Boolean = false)
}