package com.danhkenyon.engine.window

abstract class Window(
    val config: WindowConfig
) {
    abstract val handle: Long
    abstract val framebufferWidth: Int
    abstract val framebufferHeight: Int
    abstract val isCreated: Boolean

    abstract fun create()
    abstract fun destroy()

    abstract fun pollEvents()

    abstract fun shouldClose(): Boolean
    abstract fun requestClose()

    abstract fun present()

    abstract fun setTitle(title: String)
}