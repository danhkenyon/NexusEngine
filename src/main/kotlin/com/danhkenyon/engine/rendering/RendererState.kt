package com.danhkenyon.engine.rendering

enum class RendererState {
    NEW,
    INITIALIZING,
    READY,
    FRAME_STARTED,
    SHUTTING_DOWN,
    SHUTDOWN,
    FAILED
}