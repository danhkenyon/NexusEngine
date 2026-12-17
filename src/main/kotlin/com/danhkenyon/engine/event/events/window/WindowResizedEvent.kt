package com.danhkenyon.engine.event.events.window

import com.danhkenyon.engine.event.Event

data class WindowResizedEvent(val width: Int, val height: Int) : Event