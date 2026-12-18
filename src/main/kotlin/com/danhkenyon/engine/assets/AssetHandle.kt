package com.danhkenyon.engine.assets

class AssetHandle<T : Any> internal constructor(
    private val resource: T,
    private val releaseAction: () -> Unit
) : AutoCloseable {

    @Volatile
    private var closed = false

    val isClosed: Boolean
        get() = closed

    val value: T
        get() {
            check(!closed) {
                "Asset handle has already been closed"
            }

            return resource
        }

    override fun close() {
        if (closed) return

        synchronized(this) {
            if (closed) return

            closed = true
            releaseAction()
        }
    }
}