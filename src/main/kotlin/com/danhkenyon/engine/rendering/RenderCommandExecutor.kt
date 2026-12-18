package com.danhkenyon.engine.rendering

interface RenderCommandExecutor {
    fun execute(command: DrawCommand)
    fun execute(commands: Iterable<DrawCommand>) {
        for (command in commands) execute(command)
    }
}