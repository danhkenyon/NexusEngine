package com.danhkenyon.engine.rendering.resources

import java.nio.ByteBuffer

interface VertexBuffer : GPUResource {
    val sizeInBytes: Int

    fun bind()
    fun unbind()

    fun setData(data: ByteBuffer)
    fun allocate(sizeInBytes: Int)
}