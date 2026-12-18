package com.danhkenyon.engine.rendering

import com.danhkenyon.engine.core.EngineContext

class RenderContext internal constructor(
    val engine: EngineContext,
    val settings: RenderSettings
) {
    val window
        get() = engine.window
    val config
        get() = engine.config
}