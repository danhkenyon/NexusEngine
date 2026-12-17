package com.danhkenyon.engine.core

import com.danhkenyon.engine.EngineConfig
import com.danhkenyon.engine.core.logger.Logger
import com.danhkenyon.engine.event.EventBus
import com.danhkenyon.engine.input.Input
import com.danhkenyon.engine.window.Window

class EngineContext internal constructor(
    val config: EngineConfig,
    val window: Window,
    val logger: Logger,
    val eventBus: EventBus,
    val input: Input,
    private val stopAction: () -> Unit
) {
    fun stopEngine() {
        stopAction()
    }
}