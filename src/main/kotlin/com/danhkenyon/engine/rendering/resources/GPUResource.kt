package com.danhkenyon.engine.rendering.resources

interface GPUResource : AutoCloseable {
    val isDisposed: Boolean

    fun dispose()
    override fun close() {
        dispose()
    }
}