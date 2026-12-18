package com.danhkenyon.engine.rendering.resources

interface VertexArray : GPUResource {
    fun bind()
    fun unbind()

    fun setVertexBuffer(buffer: VertexBuffer, layout: VertexLayout)
    fun setIndexBuffer(buffer: IndexBuffer)

    val indexBuffer: IndexBuffer?
}