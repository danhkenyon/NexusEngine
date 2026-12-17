package com.danhkenyon.engine.event.events.engine

import com.danhkenyon.engine.event.Event

data class EngineErrorEvent(val message: String, val throwable: Throwable) : Event