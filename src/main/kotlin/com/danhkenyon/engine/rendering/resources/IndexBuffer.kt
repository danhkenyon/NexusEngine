package com.danhkenyon.engine.rendering.resources

interface IndexBuffer : GPUResource {
    val indexCount: Int

    fun bind()
    fun unbind()

    fun setData(indices: IntArray)
}