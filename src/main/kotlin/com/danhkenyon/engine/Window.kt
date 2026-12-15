package com.danhkenyon.engine

class Window(
    private var title: String = "Nexus Window",
    private var width: Int = 1080,
    private var height: Int = 720,
    private var vsync: Boolean = false,
) {
    private var handle: Long = -1L

    fun init() {}
    fun run() {}
    fun shutdown() {}

    fun getHandle(): Long = handle
    fun getTitle(): String = title
    fun getWidth(): Int = width
    fun getHeight(): Int = height
    fun getVsync(): Boolean = vsync

    fun setTitle(title: String) {
        this.title = title
    }
    fun setWidth(width: Int) {
        this.width = width
    }
    fun setHeight(height: Int) {
        this.height = height
    }
    fun setVsync(vsync: Boolean) {
        this.vsync = vsync
    }
}